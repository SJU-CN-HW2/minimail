package com.chuseok22.minimail.server.imap.executor.append;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.ImapConstant;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.Mailbox;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.network.Session;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * APPEND: 메일 한 통을 로그인한 회원의 메일함에 넣는 명령 (RFC 3501 6.3.11)
 * - 로그인 이후 (AUTHENTICATED, SELECTED) 사용가능
 * - 형식: APPEND 메일함 [(플래그 ...)] {바이트수} - 날짜 인자는 지원하지 않음 (BAD)
 * - 플래그는 \Seen, \Deleted 만 (그 밖은 NO), 크기는 10MB 까지 (넘으면 NO)
 * - 검증을 모두 통과해야 "+" 계속 응답을 보내고 본문을 받음 - 실패면 "+" 없이 바로 태그 응답
 * - 본문의 줄 끝은 CRLF 로 맞춰 저장 (FETCH 가 줄 단위로 다시 보낼 때 바이트 수가 맞도록)
 * C: A1 APPEND Sent (\Seen) {25}
 * S: + Ready for literal data
 * C: (본문 25바이트)
 * S: A1 OK APPEND completed
 *
 * @author 백지훈
 */
@Slf4j
@RequiredArgsConstructor
public class ImapAppendExecutor {

  // 본문 바이트 수를 알리는 literal ex) {25}
  private static final Pattern LITERAL_PATTERN = Pattern.compile("\\{(\\d+)}");
  // long 범위를 넘지 않게 자리수로 먼저 거름 - 10자리면 이미 10MB 보다 훨씬 큼
  private static final int MAXIMUM_LITERAL_DIGITS = 10;
  private static final String OPEN_PARENTHESIS = "(";
  private static final String CLOSE_PARENTHESIS = ")";
  private static final String LINE_FEED = "\n";
  private static final String LINE_TERMINATOR = "\r\n";

  private final MailboxRepository mailboxRepository;
  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    // 로그인 이후 상태 검증
    sessionContext.requireAuthenticatedState();

    // 인자 형식 검증 - 메일함, 플래그, 본문 크기
    List<String> arguments = command.arguments();
    if (arguments.size() < 2) {
      throw invalidSyntax(arguments);
    }
    long literalLength = parseLiteralLength(arguments.getLast(), arguments);
    List<String> flagTokens = parseFlagTokens(arguments.subList(1, arguments.size() - 1), arguments);

    // 메일함 존재 검증 - 없으면 NO
    Mailbox mailbox = mailboxRepository.findByMemberIdAndName(sessionContext.getMember().id(), arguments.getFirst())
      .orElseThrow(() -> new MailServerException(ServerErrorCode.MAILBOX_NOT_FOUND));

    // 플래그 검증 - \Seen, \Deleted 만
    boolean seen = false;
    boolean deleted = false;
    for (String flagToken : flagTokens) {
      if (flagToken.equalsIgnoreCase(ImapConstant.IMAP_FLAG_SEEN)) {
        seen = true;
      } else if (flagToken.equalsIgnoreCase(ImapConstant.IMAP_FLAG_DELETED)) {
        deleted = true;
      } else {
        log.warn("[IMAP]: APPEND 에서 지원하지 않는 플래그입니다 - 플래그: {}", flagToken);
        throw new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_FLAG);
      }
    }

    // 크기 검증 - 10MB 초과면 NO
    if (literalLength > ImapConstant.MAXIMUM_APPEND_BYTES) {
      throw tooLarge(String.valueOf(literalLength));
    }

    // 검증 통과 - 본문을 받음
    ImapReplyWriter.continuation(session, ImapConstant.IMAP_CONTINUATION_READY);
    byte[] literal = session.readBytes((int) literalLength);
    String restOfCommand = session.readLine();
    if (restOfCommand == null) {
      throw new MailServerException(ServerErrorCode.TCP_CONNECTION_FAILED);
    }
    if (!restOfCommand.isEmpty()) {
      log.warn("[IMAP]: APPEND 본문 뒤에 다른 인자가 있습니다 - 나머지: {}", restOfCommand);
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }

    // 저장 - 플래그가 있으면 저장 후 플래그 갱신
    Mail mail = mailRepository.insert(mailbox.id(), normalizeLineEndings(literal));
    if (seen || deleted) {
      mailRepository.updateFlags(mail.id(), seen, deleted);
    }
    log.info("IMAP APPEND 수신 mailbox={} bytes={}", mailbox.name(), literalLength);
    ImapReplyWriter.completed(session, command);
  }

  /**
   * 마지막 인자 {n} 에서 n 추출 - 형식이 틀리면 BAD, 자리수가 너무 많으면 크기 초과 NO
   */
  private long parseLiteralLength(String literalToken, List<String> arguments) {
    Matcher matcher = LITERAL_PATTERN.matcher(literalToken);
    if (!matcher.matches()) {
      throw invalidSyntax(arguments);
    }
    String digits = matcher.group(1);
    if (digits.length() > MAXIMUM_LITERAL_DIGITS) {
      throw tooLarge(digits);
    }
    return Long.parseLong(digits);
  }

  /**
   * 메일함과 literal 사이 인자 - 없거나 ( 플래그 ... ) 형식만 허용 (날짜 인자 등은 BAD)
   */
  private List<String> parseFlagTokens(List<String> middleArguments, List<String> arguments) {
    if (middleArguments.isEmpty()) {
      return List.of();
    }
    boolean wrappedInParentheses = middleArguments.size() >= 2
      && OPEN_PARENTHESIS.equals(middleArguments.getFirst())
      && CLOSE_PARENTHESIS.equals(middleArguments.getLast());
    if (!wrappedInParentheses) {
      throw invalidSyntax(arguments);
    }
    List<String> flagTokens = middleArguments.subList(1, middleArguments.size() - 1);
    if (flagTokens.contains(OPEN_PARENTHESIS) || flagTokens.contains(CLOSE_PARENTHESIS)) {
      throw invalidSyntax(arguments);
    }
    return List.copyOf(flagTokens);
  }

  /**
   * 줄 끝을 모두 CRLF 로 맞춤 (CR, LF 단독도 줄 끝으로 봄) - 비어 있지 않으면 마지막 줄도 CRLF 로 끝냄
   */
  private byte[] normalizeLineEndings(byte[] literal) {
    String text = new String(literal, StandardCharsets.UTF_8)
      .replace(LINE_TERMINATOR, LINE_FEED)
      .replace("\r", LINE_FEED);
    if (!text.isEmpty() && !text.endsWith(LINE_FEED)) {
      text = text + LINE_FEED;
    }
    return text.replace(LINE_FEED, LINE_TERMINATOR).getBytes(StandardCharsets.UTF_8);
  }

  private MailServerException invalidSyntax(List<String> arguments) {
    log.warn("[IMAP]: APPEND 인자 형식이 올바르지 않습니다 - 인자: {}", arguments);
    return new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
  }

  private MailServerException tooLarge(String literalLength) {
    log.warn("[IMAP]: APPEND 메일 크기 제한 초과 - 바이트 수: {}", literalLength);
    return new MailServerException(ServerErrorCode.IMAP_APPEND_TOO_LARGE);
  }
}
