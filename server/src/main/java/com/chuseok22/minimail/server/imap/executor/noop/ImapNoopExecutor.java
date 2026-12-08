package com.chuseok22.minimail.server.imap.executor.noop;

import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.imap.session.ImapSessionState;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.network.Session;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * NOOP: 아무 일도 하지 않는 명령 - 응답하는 김에 메일함 변화를 알림 (RFC 3501 6.1.2)
 * 1. 연결이 끊기지 않았는지 확인, 서버의 읽기 제한 시간을 늘리는 신호 (keepalive)
 * 2. 메일함을 열어 둔 상태면 그 뒤 새로 들어온 메일을 * n EXISTS 로 알림
 * - 새 메일 = SELECT 때 기억한 UID 중 가장 큰 값보다 큰 UID, 기억한 UID 목록 뒤에 붙임 (메시지 번호 부여)
 * - 다른 세션이 지운 메일은 알리지 않고 목록에서도 빼지 않음 (FETCH 가 건너뜀)
 * C: A2 NOOP
 * S: * 3 EXISTS
 * S: A2 OK NOOP completed
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class ImapNoopExecutor {

  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    command.requireArgumentCount(0);
    if (sessionContext.getImapSessionState() == ImapSessionState.SELECTED) {
      reportNewMails(session, sessionContext);
    }
    ImapReplyWriter.completed(session, command);
  }

  /**
   * SELECT 이후 새로 들어온 메일이 있으면 UID 목록에 붙이고 전체 개수를 EXISTS 로 알림
   */
  private void reportNewMails(Session session, ImapSessionContext sessionContext) {
    List<Long> knownUids = sessionContext.getUids();
    long largestKnownUid = knownUids.stream().mapToLong(Long::longValue).max().orElse(0);
    List<Long> newUids = mailRepository.findAllByMailboxId(sessionContext.getMailbox().id()).stream()
      .map(Mail::uid)
      .filter(uid -> uid > largestKnownUid)
      .sorted()
      .toList();
    if (newUids.isEmpty()) {
      return;
    }
    List<Long> updatedUids = new ArrayList<>(knownUids);
    updatedUids.addAll(newUids);
    sessionContext.updateUids(updatedUids);
    ImapReplyWriter.exists(session, updatedUids.size());
  }
}
