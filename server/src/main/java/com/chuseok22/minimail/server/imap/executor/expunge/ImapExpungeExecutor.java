package com.chuseok22.minimail.server.imap.executor.expunge;

import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.imap.session.ImapSessionState;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.network.Session;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * EXPUNGE: \Deleted 플래그가 붙은 메일을 메일함에서 완전히 지우는 명령
 * - 메일함을 연 이후 (SELECTED), 읽기·쓰기로 연 경우에만 사용가능 (EXAMINE 으로 열었으면 NO)
 * - 지운 메일마다 * n EXPUNGE 응답 - 앞 번호가 밀리지 않도록 큰 번호부터 보냄
 * - 세션이 보관한 UID 목록에서도 지운 메일을 뺌 (남은 메일의 번호가 당겨짐)
 * C: A1 EXPUNGE
 * S: * 4 EXPUNGE
 * S: * 2 EXPUNGE
 * S: A1 OK EXPUNGE completed
 * 읽기 전용이면 -> S: A1 NO 읽기 전용으로 연 메일함은 변경할 수 없습니다
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
@Slf4j
public class ImapExpungeExecutor {

  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    // 메일함 SELECTED 상태 검증
    sessionContext.requireState(ImapSessionState.SELECTED);
    // argument 개수 검증
    command.requireArgumentCount(0);
    // 읽기·쓰기로 연 메일함인지 검증
    sessionContext.requireWritableMailbox();

    // 삭제 표시된 메일 삭제 - 이 세션이 SELECT 한 뒤 다른 세션이 표시한 메일도 함께 지워짐
    Set<Long> deletedUids = Set.copyOf(mailRepository.deleteMarkedAsDeleted(sessionContext.getMailbox().id()));

    // 세션의 UID 목록에 있는 메일만 번호를 알 수 있으므로 번호가 있는 메일만 응답 (큰 번호부터)
    List<Long> uids = sessionContext.getUids();
    for (int index = uids.size() - 1; index >= 0; index--) {
      if (deletedUids.contains(uids.get(index))) {
        ImapReplyWriter.expunge(session, index + 1);
      }
    }
    sessionContext.updateUids(uids.stream().filter(uid -> !deletedUids.contains(uid)).toList());

    log.info("[IMAP]: EXPUNGE 완료 - 삭제된 메일 수: {}", deletedUids.size());
    ImapReplyWriter.completed(session, command);
  }
}
