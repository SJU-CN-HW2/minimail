package com.chuseok22.minimail.server.imap.executor.store;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.ImapConstant;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.command.ImapSequenceSetKind;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.imap.session.ImapSessionState;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.network.Session;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * STORE: 메일의 플래그(\Seen, \Deleted)를 바꾸는 명령
 * - 메일함을 연 이후 (SELECTED), 읽기·쓰기로 연 경우에만 사용가능 (EXAMINE 으로 열었으면 NO)
 * - 인자는 메시지 번호 집합, 바꾸는 방식 (FLAGS / +FLAGS / -FLAGS), 플래그 (괄호로 묶거나 하나씩 나열)
 * - 바꾸는 방식에 .SILENT 를 붙이면 바뀐 플래그 응답을 보내지 않음 (ex. +FLAGS.SILENT)
 * - 지원하는 플래그는 \Seen, \Deleted 두 개 - 그 밖의 플래그는 NO
 * C: A1 STORE 1:2 +FLAGS (\Seen)
 * S: * 1 FETCH (FLAGS (\Seen))
 * S: * 2 FETCH (FLAGS (\Seen \Deleted))
 * S: A1 OK STORE completed
 * 형식이 틀리면 -> S: A1 BAD IMAP 명령어에 오류가 있습니다
 * 지원하지 않는 플래그면 -> S: A1 NO 지원하지 않는 플래그입니다 (\Seen, \Deleted 만 지원합니다)
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
@Slf4j
public class ImapStoreExecutor {

  // 바꾼 플래그 응답을 보내지 않는 표시 - 바꾸는 방식 뒤에 붙임
  private static final String SILENT_SUFFIX = ".SILENT";

  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    execute(session, sessionContext, command, ImapSequenceSetKind.MESSAGE_NUMBER);
  }

  /**
   * 번호 집합의 숫자가 무엇을 가리키는지 지정해서 실행 - UID STORE 는 UID 로 지정
   */
  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command, ImapSequenceSetKind sequenceSetKind) {
    // 메일함 SELECTED 상태 검증
    sessionContext.requireState(ImapSessionState.SELECTED);
    // 인자 형식과 플래그 검증
    ImapFlagUpdateRequest flagUpdate = parseFlagUpdate(command.arguments());
    // 읽기·쓰기로 연 메일함인지 검증
    sessionContext.requireWritableMailbox();

    // 번호 집합 -> 메시지 번호 목록 (arguments 첫번째 인자)
    List<Long> uids = sessionContext.getUids();
    List<Integer> messageNumbers = sequenceSetKind.resolve(command.arguments().getFirst(), uids);

    for (int messageNumber : messageNumbers) {
      // 메시지 번호 -> UID -> 메일 (SELECT 이후 다른 세션이 지웠으면 건너뜀)
      long uid = uids.get(messageNumber - 1);
      Optional<Mail> found = mailRepository.findByMailboxIdAndUid(sessionContext.getMailbox().id(), uid);
      if (found.isEmpty()) {
        log.warn("[IMAP]: SELECT 이후 삭제된 메일이라 STORE 에서 건너뜁니다 - 메시지 번호: {}, UID: {}", messageNumber, uid);
        continue;
      }
      Mail mail = found.get();

      boolean seen = flagUpdate.updateMode().apply(mail.seen(), flagUpdate.seen());
      boolean deleted = flagUpdate.updateMode().apply(mail.deleted(), flagUpdate.deleted());
      // 값이 바뀌었을 때만 저장
      if (seen != mail.seen() || deleted != mail.deleted()) {
        mailRepository.updateFlags(mail.id(), seen, deleted);
      }
      if (!flagUpdate.silent()) {
        String flagValues = "FLAGS " + ImapReplyWriter.flagList(seen, deleted);
        // UID STORE 응답에는 UID 를 포함해야 함 (RFC 3501 6.4.8)
        if (sequenceSetKind == ImapSequenceSetKind.UID) {
          flagValues += " UID " + mail.uid();
        }
        ImapReplyWriter.fetch(session, messageNumber, flagValues);
      }
    }
    ImapReplyWriter.completed(session, command);
  }

  /**
   * 인자 형식 검증 후 플래그 변경 내용 추출
   * 형식: 번호집합 바꾸는방식 ( 플래그 ... ) / 번호집합 바꾸는방식 플래그 플래그 ... -> 형식이 틀리면 BAD
   * 플래그는 괄호 안이 비어 있어도 됨 (FLAGS () 는 모든 플래그 해제)
   */
  private ImapFlagUpdateRequest parseFlagUpdate(List<String> arguments) {
    // 최소 3개 - 번호집합, 바꾸는방식, 플래그 (괄호 형식이면 괄호 2개)
    if (arguments.size() < 3) {
      throw invalidSyntax(arguments);
    }

    // 바꾸는 방식 - 뒤에 .SILENT 가 붙으면 응답 생략
    String attribute = arguments.get(1).toUpperCase(Locale.ROOT);
    boolean silent = attribute.endsWith(SILENT_SUFFIX);
    ImapFlagUpdateMode updateMode = ImapFlagUpdateMode.from(
      silent ? attribute.substring(0, attribute.length() - SILENT_SUFFIX.length()) : attribute);

    // 플래그 목록 - 괄호 형식이면 괄호를 벗겨냄
    List<String> flagTokens;
    if ("(".equals(arguments.get(2))) {
      if (!")".equals(arguments.getLast())) {
        throw invalidSyntax(arguments);
      }
      flagTokens = arguments.subList(3, arguments.size() - 1);
    } else {
      flagTokens = arguments.subList(2, arguments.size());
    }

    // 괄호가 남아 있으면 형식 오류 (BAD) - 플래그 종류 검증(NO) 보다 먼저
    boolean hasParenthesis = flagTokens.stream().anyMatch(
      token -> "(".equals(token) || ")".equals(token));
    if (hasParenthesis) {
      throw invalidSyntax(arguments);
    }

    boolean seen = false;
    boolean deleted = false;
    for (String flagToken : flagTokens) {
      if (ImapConstant.IMAP_FLAG_SEEN.equalsIgnoreCase(flagToken)) {
        seen = true;
      } else if (ImapConstant.IMAP_FLAG_DELETED.equalsIgnoreCase(flagToken)) {
        deleted = true;
      } else {
        log.warn("[IMAP]: 지원하지 않는 플래그입니다 - 플래그: {}", flagToken);
        throw new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_FLAG);
      }
    }
    return new ImapFlagUpdateRequest(updateMode, silent, seen, deleted);
  }

  private MailServerException invalidSyntax(List<String> arguments) {
    log.warn("[IMAP]: STORE 인자 형식이 올바르지 않습니다 - 인자: {}", arguments);
    return new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
  }
}
