package com.chuseok22.minimail.server.imap.executor.copy;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.command.ImapSequenceSetKind;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.imap.session.ImapSessionState;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.Mailbox;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.network.Session;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * COPY: 선택한 메일함의 메일을 다른 메일함으로 복사하는 명령
 * - 메일함을 연 이후 (SELECTED) 사용가능 - 읽기 전용(EXAMINE)으로 열었어도 가능 (바뀌는 곳은 대상 메일함)
 * - 인자는 메시지 번호 집합과 대상 메일함 이름
 * - 복사본은 대상 메일함의 새 UID를 받고, 본문·수신 시각·플래그는 원본 그대로
 * - 여러 메일은 전부 복사되거나 전부 복사되지 않음 (중간에 실패하면 대상 메일함은 복사 전 상태로 돌아감)
 * - 대상 메일함이 없으면 NO - 이 서버는 메일함을 만들 수 없으므로 [TRYCREATE] 는 붙이지 않음
 * - 지금 선택한 메일함으로 복사하면 복사본이 이 세션의 메일 목록 끝에 붙고 * n EXISTS 로 새 메시지 수를 알림
 * C: A1 COPY 2:4 Trash
 * S: A1 OK COPY completed
 * 번호가 범위를 벗어나거나 형식이 틀리면 -> S: A1 BAD IMAP 명령어에 오류가 있습니다
 * 대상 메일함이 없으면 -> S: A1 NO 메일함을 찾을 수 없습니다
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
@Slf4j
public class ImapCopyExecutor {

  private final MailboxRepository mailboxRepository;
  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    execute(session, sessionContext, command, ImapSequenceSetKind.MESSAGE_NUMBER);
  }

  /**
   * 번호 집합의 숫자가 무엇을 가리키는지 지정해서 실행 - UID COPY 는 UID 로 지정
   */
  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command, ImapSequenceSetKind sequenceSetKind) {
    // 메일함 SELECTED 상태 검증
    sessionContext.requireState(ImapSessionState.SELECTED);
    // argument 개수 검증 - 번호 집합, 대상 메일함 이름
    command.requireArgumentCount(2);

    // 번호 집합 -> 메시지 번호 목록 (arguments 첫번째 인자) - 형식 검증(BAD) 을 메일함 조회(NO) 보다 먼저
    List<Long> uids = sessionContext.getUids();
    List<Integer> messageNumbers = sequenceSetKind.resolve(command.arguments().getFirst(), uids);

    // 대상 메일함 (arguments 두번째 인자)
    String targetMailboxName = command.arguments().get(1);
    Mailbox targetMailbox = mailboxRepository.findByMemberIdAndName(sessionContext.getMember().id(), targetMailboxName)
      .orElseThrow(() -> new MailServerException(ServerErrorCode.MAILBOX_NOT_FOUND));

    // 메시지 번호 -> UID -> 메일 (SELECT 이후 다른 세션이 지웠으면 건너뜀)
    List<UUID> mailIds = new ArrayList<>();
    for (int messageNumber : messageNumbers) {
      long uid = uids.get(messageNumber - 1);
      Optional<Mail> mail = mailRepository.findByMailboxIdAndUid(sessionContext.getMailbox().id(), uid);
      if (mail.isEmpty()) {
        log.warn("[IMAP]: SELECT 이후 삭제된 메일이라 COPY 에서 건너뜁니다 - 메시지 번호: {}, UID: {}", messageNumber, uid);
        continue;
      }
      mailIds.add(mail.get().id());
    }

    // 복사할 메일이 있을 때만 - 한 트랜잭션으로 전부 복사
    if (!mailIds.isEmpty()) {
      List<Mail> copies = mailRepository.copyAll(mailIds, targetMailbox.id());
      // 지금 선택한 메일함으로 복사했으면 복사본을 이 세션의 UID 목록 끝에 붙이고 새 메시지 수를 알림
      if (targetMailbox.id().equals(sessionContext.getMailbox().id())) {
        List<Long> updatedUids = new ArrayList<>(uids);
        copies.forEach(copy -> updatedUids.add(copy.uid()));
        sessionContext.updateUids(updatedUids);
        ImapReplyWriter.exists(session, updatedUids.size());
      }
    }
    ImapReplyWriter.completed(session, command);
  }
}
