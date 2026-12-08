package com.chuseok22.minimail.server.imap.executor.close;

import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.imap.session.ImapSessionState;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.network.Session;
import lombok.RequiredArgsConstructor;

/**
 * CLOSE: 선택한 메일함을 닫는 명령
 * - 메일함을 연 이후 (SELECTED) 사용가능
 * - 읽기·쓰기로 열었으면 \Deleted 메일을 먼저 지움 (EXPUNGE 와 달리 * n EXPUNGE 응답은 보내지 않음)
 * - 읽기 전용(EXAMINE)으로 열었으면 아무것도 지우지 않고 닫기만 함
 * - 닫은 뒤에는 로그인 상태 (AUTHENTICATED) 로 돌아감
 * C: A1 CLOSE
 * S: A1 OK CLOSE completed
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class ImapCloseExecutor {

  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    // 메일함 SELECTED 상태 검증
    sessionContext.requireState(ImapSessionState.SELECTED);
    // argument 개수 검증
    command.requireArgumentCount(0);

    // 읽기·쓰기로 열었을 때만 삭제 표시된 메일을 지움 - 삭제에 실패하면 선택된 상태 그대로 유지
    if (!sessionContext.isReadOnly()) {
      mailRepository.deleteMarkedAsDeleted(sessionContext.getMailbox().id());
    }
    sessionContext.clearSelection();
    ImapReplyWriter.completed(session, command);
  }
}
