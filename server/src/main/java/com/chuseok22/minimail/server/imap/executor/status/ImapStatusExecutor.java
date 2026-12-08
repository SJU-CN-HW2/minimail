package com.chuseok22.minimail.server.imap.executor.status;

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
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * STATUS: 메일함을 열지 않고 상태 정보(메시지 수 등)만 조회하는 명령
 * - 로그인 이후 사용가능 (AUTHENTICATED / SELECTED)
 * - 인자는 메일함 이름과 괄호로 묶은 조회 항목 (MESSAGES, RECENT, UIDNEXT, UIDVALIDITY, UNSEEN)
 * - 세션 상태를 바꾸지 않음 (현재 선택한 메일함 유지, 메일의 플래그도 바꾸지 않음)
 * C: A1 STATUS INBOX (MESSAGES UIDNEXT UNSEEN)
 * S: * STATUS "INBOX" (MESSAGES 3 UIDNEXT 4 UNSEEN 2)
 * S: A1 OK STATUS completed
 * 메일함이 없으면 -> S: A1 NO 메일함을 찾을 수 없습니다
 * 항목 형식이 틀리면 -> S: A1 BAD IMAP 명령어에 오류가 있습니다
 * MESSAGES 3 UIDNEXT 4 UNSEEN 2 -> 총 메일이 3개 / 다음 메일의 UID는 4 / 아직 안읽은 메일 2개
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
@Slf4j
public class ImapStatusExecutor {

  private final MailboxRepository mailboxRepository;
  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    // 로그인 이후 상태 검증
    sessionContext.requireAuthenticatedState();
    // 조회 항목 형식 검증 - 메일함을 찾기 전에 문법부터 확인
    List<ImapMailboxStatusItem> statusItems = parseStatusItems(command);

    // arguments 첫번째 인자가 mailbox
    String mailboxName = command.arguments().getFirst();
    Mailbox mailbox = mailboxRepository.findByMemberIdAndName(sessionContext.getMember().id(), mailboxName)
      .orElseThrow(() -> new MailServerException(ServerErrorCode.MAILBOX_NOT_FOUND));

    // 메시지 수, 안 읽은 메시지 수가 필요할 때만 메일을 읽음 TODO: 본문 없는 개수 조회가 생기면 교체
    List<Mail> mails = needsMails(statusItems) ? mailRepository.findAllByMailboxId(mailbox.id()) : List.of();

    // 요청한 순서대로 "항목 값" 이어붙임 ex) MESSAGES 3 UIDNEXT 4
    String statusValues = statusItems.stream()
      .map(statusItem -> statusItem.name() + " " + statusValue(statusItem, mailbox, mails))
      .collect(Collectors.joining(" "));

    // 메일함 이름은 DB 에 저장된 이름으로 응답 (ex. inbox 요청 -> INBOX)
    ImapReplyWriter.status(session, mailbox.name(), statusValues);
    ImapReplyWriter.completed(session, command);
  }

  /**
   * 인자 형식 검증 후 조회 항목 추출 - BAD 응답
   * 형식: 메일함이름 ( 항목 항목 ... ) -> 최소 4개 (이름, 여는 괄호, 항목 1개, 닫는 괄호)
   */
  private List<ImapMailboxStatusItem> parseStatusItems(ImapCommand command) {
    List<String> arguments = command.arguments();
    boolean wellFormed = arguments.size() >= 4
      && "(".equals(arguments.get(1))
      && ")".equals(arguments.getLast());
    if (!wellFormed) {
      log.warn("[IMAP]: STATUS 인자 형식이 올바르지 않습니다 - 명령어: {}", command);
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }
    return arguments.subList(2, arguments.size() - 1).stream()
      .map(ImapMailboxStatusItem::from)
      .toList();
  }

  /**
   * 메일 목록이 있어야 계산할 수 있는 항목이 있는지 확인
   */
  private boolean needsMails(List<ImapMailboxStatusItem> statusItems) {
    return statusItems.contains(ImapMailboxStatusItem.MESSAGES) || statusItems.contains(ImapMailboxStatusItem.UNSEEN);
  }

  /**
   * 항목별 값 계산
   */
  private long statusValue(ImapMailboxStatusItem statusItem, Mailbox mailbox, List<Mail> mails) {
    return switch (statusItem) {
      case MESSAGES -> mails.size();
      // TODO: \Recent 구현 이슈에서 변경 - 현재는 0 고정 (SELECT 응답과 동일)
      case RECENT -> ImapConstant.IMAP_RECENT_COUNT;
      case UIDNEXT -> mailbox.nextUid();
      case UIDVALIDITY -> mailbox.uidValidity();
      case UNSEEN -> mails.stream().filter(mail -> !mail.seen()).count();
    };
  }
}
