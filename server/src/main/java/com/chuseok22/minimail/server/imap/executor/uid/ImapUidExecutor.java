package com.chuseok22.minimail.server.imap.executor.uid;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.command.ImapCommandType;
import com.chuseok22.minimail.server.imap.command.ImapSequenceSetKind;
import com.chuseok22.minimail.server.imap.executor.copy.ImapCopyExecutor;
import com.chuseok22.minimail.server.imap.executor.fetch.ImapFetchExecutor;
import com.chuseok22.minimail.server.imap.executor.store.ImapStoreExecutor;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.imap.session.ImapSessionState;
import com.chuseok22.minimail.server.network.Session;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * UID: FETCH, STORE, COPY 를 메시지 번호 대신 UID 로 실행하는 명령
 * - 메일함을 연 이후 (SELECTED) 사용가능
 * - 첫 인자는 실행할 명령 (FETCH / STORE / COPY), 나머지는 그 명령의 인자 - 번호 집합의 숫자가 UID 를 뜻함
 * - 메일함에 없는 UID 는 오류 없이 무시하고, * 는 가장 큰 UID
 * - 응답의 * n FETCH 에서 n 은 UID 가 아니라 메시지 번호이고, 응답에는 UID 가 항상 포함됨
 * - 실제 처리는 FETCH, STORE, COPY 실행 클래스가 하고 번호 집합을 푸는 방식만 UID 로 바꿔서 호출
 * C: A1 UID FETCH 11:12 (FLAGS)
 * S: * 2 FETCH (FLAGS () UID 11)
 * S: * 3 FETCH (FLAGS (\Seen) UID 12)
 * S: A1 OK FETCH completed
 * FETCH, STORE, COPY 가 아니면 -> S: A1 BAD IMAP 에서 지원하지 않는 command 입니다
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class ImapUidExecutor {

  private final ImapFetchExecutor imapFetchExecutor;
  private final ImapStoreExecutor imapStoreExecutor;
  private final ImapCopyExecutor imapCopyExecutor;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    // 메일함 SELECTED 상태 검증
    sessionContext.requireState(ImapSessionState.SELECTED);

    // 실행할 명령과 그 명령의 인자가 있어야 함 - 실행할 명령 (첫번째 인자)
    List<String> arguments = command.arguments();
    if (arguments.size() < 2) {
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }
    ImapCommandType targetCommandType = ImapCommandType.from(arguments.getFirst());

    // 실행할 명령이 받는 형태로 인자를 맞춤 - 첫번째 인자(명령 이름)를 뺌
    ImapCommand targetCommand = new ImapCommand(
      command.tag(), targetCommandType, List.copyOf(arguments.subList(1, arguments.size())));

    switch (targetCommandType) {
      case FETCH -> imapFetchExecutor.execute(session, sessionContext, targetCommand, ImapSequenceSetKind.UID);
      case STORE -> imapStoreExecutor.execute(session, sessionContext, targetCommand, ImapSequenceSetKind.UID);
      case COPY -> imapCopyExecutor.execute(session, sessionContext, targetCommand, ImapSequenceSetKind.UID);
      default -> throw new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_COMMAND);
    }
  }
}
