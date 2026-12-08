package com.chuseok22.minimail.server.imap.executor.list;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.ImapConstant;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.mailbox.Mailbox;
import com.chuseok22.minimail.server.mailbox.MailboxConstant;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.Member;
import com.chuseok22.minimail.server.network.Session;
import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * LIST: 로그인 한 사용자의 메일함 목록 조회
 * - 로그인 이후 (AUTHENTICATED, SELECTED) 사용가능
 * - 인자는 reference, 메일함 이름 패턴 두개
 * - 일치하는 메일함마다 * LIST 응답 한줄 씩 전송 후 마지막에 OK
 * C: A5 LIST "" "*"
 * S: * LIST (\Noinferiors) NIL "INBOX"
 * S: * LIST (\Noinferiors) NIL "Sent"
 * S: * LIST (\Noinferiors) NIL "Trash"
 * S: A5 OK LIST completed
 * 패턴이 빈 문자열이면 메일함 대신 구분자만 알려줌
 * C: A6 LIST "" ""
 * S: * LIST (\Noselect) NIL ""
 * S: A6 OK LIST completed
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
@Slf4j
public class ImapListExecutor {

  private final MailboxRepository mailboxRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    // 로그인 이후 상태 검증
    sessionContext.requireAuthenticatedState();
    // argument 개수 검증
    command.requireArgumentCount(2);

    String reference = command.arguments().getFirst();
    String pattern = command.arguments().get(1);

    // reference 는 현재 지원하지 않음 - 메일함 이름 패턴만 사용 TODO: 추후 reference 패턴 지원 예정
    if (!reference.isEmpty()) {
      log.warn("IMAP LIST 명령어에서 현재 reference 는 지원하지 않습니다. 명령어: {}", command);
      throw new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_LIST_REFERENCE);
    }

    if (pattern.isEmpty()) {
      ImapReplyWriter.list(session, ImapConstant.IMAP_ATTRIBUTE_NOSELECT, "");
    } else {
      String regex = toRegex(pattern);
      Member member = sessionContext.getMember();
      List<Mailbox> mailboxList = mailboxRepository.findAllByMemberId(member.id());
      for (Mailbox mailbox : mailboxList) {
        if (matches(regex, mailbox.name())) {
          ImapReplyWriter.list(session, ImapConstant.IMAP_ATTRIBUTE_NOINFERIORS, mailbox.name());
        }
      }
    }
    ImapReplyWriter.completed(session, command);
  }

  /**
   * IMAP 패턴을 정규식으로 변환 - * 와 % 는 아무 문자열, 나머지는 글자 그대로
   * ex) S% -> \QS\E.*
   */
  private String toRegex(String pattern) {
    StringBuilder regex = new StringBuilder();
    for (char character : pattern.toCharArray()) {
      if (character == '*' || character == '%') {
        regex.append(".*");
      } else {
        regex.append(Pattern.quote(String.valueOf(character)));
      }
    }
    return regex.toString();
  }

  /**
   * 메일함 이름이 패턴과 일치하는지 확인 - INBOX 만 대소문자를 구분하지 않음
   */
  private boolean matches(String regex, String mailboxName) {
    boolean isInbox = MailboxConstant.INBOX.equalsIgnoreCase(mailboxName);
    int flags = isInbox ? Pattern.CASE_INSENSITIVE : 0;
    return Pattern.compile(regex, flags).matcher(mailboxName).matches();
  }
}
