package com.chuseok22.minimail.server.imap.executor.select;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.ImapConstant;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.command.ImapCommandType;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.Mailbox;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.Member;
import com.chuseok22.minimail.server.network.Session;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * SELECT / EXAMINE: 메일함 하나를 열어 SELECTED 상태로 만드는 명령
 * - 로그인 이후 사용가능 (AUTHENTICATED / SELECTED)
 * - 인자는 메일함 이름 한 개
 * C: A1 SELECT INBOX
 * S: * FLAGS (\Seen \Deleted)
 * S: * 3 EXISTS
 * S: * 0 RECENT
 * S: * OK [UNSEEN 2] First unseen message
 * S: * OK [UIDVALIDITY 1] UIDs valid
 * S: * OK [UIDNEXT 4] Predicted next UID
 * S: * OK [PERMANENTFLAGS (\Seen \Deleted)] Permanent flags
 * S: A1 OK [READ-WRITE] SELECT completed
 * 메일함이 없으면 -> S: A1 NO 메일함을 찾을 수 없습니다
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class ImapSelectExecutor {

  private final MailboxRepository mailboxRepository;
  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    // 로그인 이후 상태 검증
    sessionContext.requireAuthenticatedState();
    // argument 개수 검증
    command.requireArgumentCount(1);

    // 새 메일함을 고르기 전에 이전 선택 해제
    sessionContext.clearSelection();

    // EXAMINE 의 경우 readOnly
    boolean readOnly = command.commandType() == ImapCommandType.EXAMINE;
    String mailboxName = command.arguments().getFirst();
    Member member = sessionContext.getMember();

    Mailbox mailbox = mailboxRepository.findByMemberIdAndName(member.id(), mailboxName)
      .orElseThrow(() -> new MailServerException(ServerErrorCode.MAILBOX_NOT_FOUND));
    List<Mail> mails = mailRepository.findAllByMailboxId(mailbox.id());
    List<Long> uids = mails.stream().map(Mail::uid).toList();

    sessionContext.select(mailbox, readOnly, uids);

    // FLAGS 응답
    ImapReplyWriter.untagged(session, ImapConstant.IMAP_FLAGS_RESPONSE);
    // EXISTS 응답
    ImapReplyWriter.exists(session, mails.size());
    // RECENT 응답 TODO: 추후 RECENT 구현 후 수정 필요. 현재는 0 응답 고정
    ImapReplyWriter.recent(session, ImapConstant.IMAP_RECENT_COUNT);

    // 안 읽은 메일이 없으면 UNSEEN은 보내지 않음
    int firstUnseenNumber = firstUnseenMailNumber(mails);
    if (firstUnseenNumber > 0) {
      ImapReplyWriter.okWithCode(session,"UNSEEN " + firstUnseenNumber, "First unseen message");
    }
    // UIDVALIDITY 응답
    ImapReplyWriter.okWithCode(session, "UIDVALIDITY " + mailbox.uidValidity(), "UIDs valid");
    // UIDNEXT 응답
    ImapReplyWriter.okWithCode(session, "UIDNEXT " + mailbox.nextUid(), "Predicted next UID");

    String permanentFlags = determinePermanentFlags(readOnly);
    // PERMANENTFLAGS 응답
    ImapReplyWriter.okWithCode(session, "PERMANENTFLAGS " + permanentFlags, "Permanent flags");

    String responseCode = determineResponseCode(readOnly);
    // COMPLETED 응답
    ImapReplyWriter.completed(session, command, responseCode);
  }

  /**
   * 처음으로 안 읽은 메일의 메시지 번호(1부터) - 안읽은 메일이 없으면 0
   */
  private int firstUnseenMailNumber(List<Mail> mails) {
    for (int index = 0; index < mails.size(); index++) {
      if (!mails.get(index).seen()) {
        return index + 1;
      }
    }
    return 0;
  }

  /**
   * readOnly 여부에 따른 PERMANENTFLAGS 결정
   */
  private String determinePermanentFlags(boolean readOnly) {
    return readOnly ? ImapConstant.IMAP_PERMANENT_FLAGS_READ_ONLY : ImapConstant.IMAP_PERMANENT_FLAGS_READ_WRITE;
  }

  /**
   * readOnly 여부에 따른 ResponseCode 결정
   */
  private String determineResponseCode(boolean readOnly) {
    return readOnly ? ImapConstant.IMAP_CODE_READ_ONLY : ImapConstant.IMAP_CODE_READ_WRITE;
  }
}
