package com.chuseok22.minimail.server.imap;

import com.chuseok22.minimail.server.common.GlobalExceptionHandler;
import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.command.ImapCommandParser;
import com.chuseok22.minimail.server.imap.executor.append.ImapAppendExecutor;
import com.chuseok22.minimail.server.imap.executor.close.ImapCloseExecutor;
import com.chuseok22.minimail.server.imap.executor.copy.ImapCopyExecutor;
import com.chuseok22.minimail.server.imap.executor.expunge.ImapExpungeExecutor;
import com.chuseok22.minimail.server.imap.executor.fetch.ImapFetchExecutor;
import com.chuseok22.minimail.server.imap.executor.list.ImapListExecutor;
import com.chuseok22.minimail.server.imap.executor.noop.ImapNoopExecutor;
import com.chuseok22.minimail.server.imap.executor.select.ImapSelectExecutor;
import com.chuseok22.minimail.server.imap.executor.status.ImapStatusExecutor;
import com.chuseok22.minimail.server.imap.executor.store.ImapStoreExecutor;
import com.chuseok22.minimail.server.imap.executor.uid.ImapUidExecutor;
import com.chuseok22.minimail.server.imap.reply.ImapReplyStatus;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.imap.session.ImapSessionState;
import com.chuseok22.minimail.server.member.Member;
import com.chuseok22.minimail.server.member.MemberRepository;
import com.chuseok22.minimail.server.network.ProtocolHandler;
import com.chuseok22.minimail.server.network.Session;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * IMAP 연결 하나 처리
 * IMAP 응답은 두 종류
 * 1. 태그 없는 응답 (*)
 * 2. 태그 있는 응답
 *
 * @author 백지훈
 */
@Slf4j
@RequiredArgsConstructor
public class ImapHandler implements ProtocolHandler {

  private final ImapCommandParser imapCommandParser;
  private final MemberRepository memberRepository;
  private final ImapListExecutor imapListExecutor;
  private final ImapSelectExecutor imapSelectExecutor;
  private final ImapStatusExecutor imapStatusExecutor;
  private final ImapFetchExecutor imapFetchExecutor;
  private final ImapExpungeExecutor imapExpungeExecutor;
  private final ImapCloseExecutor imapCloseExecutor;
  private final ImapStoreExecutor imapStoreExecutor;
  private final ImapCopyExecutor imapCopyExecutor;
  private final ImapUidExecutor imapUidExecutor;
  private final ImapAppendExecutor imapAppendExecutor;
  private final ImapNoopExecutor imapNoopExecutor;
  private final ImapSessionContext imapSessionContext = new ImapSessionContext();

  /**
   * 클라이언트 접속 시 가장 먼저 호출됨
   * IMAP은 서버가 먼저 인사말 보냄
   */
  @Override
  public void onConnect(Session session) {
    ImapReplyWriter.untagged(session, ImapConstant.IMAP_GREETING);
  }

  /**
   * 클라이언트가 보낸 한 줄 처리
   */
  @Override
  public void onLine(Session session, String line) {
    String tag = imapCommandParser.extractTag(line);
    try {
      ImapCommand command = imapCommandParser.parse(line);
      execute(session, command);
    } catch (RuntimeException exception) {
      respondToFailure(session, tag, GlobalExceptionHandler.toMailServerException(exception));
    }
  }

  @Override
  public void onDisconnect(Session session) {
    ProtocolHandler.super.onDisconnect(session);
  }

  /**
   * 명령 종류에 따른 처리
   */
  private void execute(Session session, ImapCommand command) {
    switch (command.commandType()) {
      case CAPABILITY -> capability(session, command);
      case NOOP -> imapNoopExecutor.execute(session, imapSessionContext, command);
      case LOGOUT -> logout(session, command);
      case LOGIN -> login(session, command);
      case LIST -> imapListExecutor.execute(session, imapSessionContext, command);
      case SELECT, EXAMINE -> imapSelectExecutor.execute(session, imapSessionContext, command);
      case STATUS -> imapStatusExecutor.execute(session, imapSessionContext, command);
      case FETCH -> imapFetchExecutor.execute(session, imapSessionContext, command);
      case EXPUNGE -> imapExpungeExecutor.execute(session, imapSessionContext, command);
      case CLOSE -> imapCloseExecutor.execute(session, imapSessionContext, command);
      case STORE -> imapStoreExecutor.execute(session, imapSessionContext, command);
      case COPY -> imapCopyExecutor.execute(session, imapSessionContext, command);
      case UID -> imapUidExecutor.execute(session, imapSessionContext, command);
      case APPEND -> imapAppendExecutor.execute(session, imapSessionContext, command);
      // TODO: 명령이 추가되면 case 추가하여 구현
      default -> throw new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_COMMAND);
    }
  }

  /**
   * 오류를 IMAP 응답으로 번역
   * 1. 소켓 오류 - 연결이 이미 깨졌으므로 응답하지 않고 던짐
   * 2. 문법 오류 & 지원하지 않는 명령 & 맞지 않는 상태 - Client 잘못이므로 BAD 응답
   * 3. 로그인 실패 & 지원하지 않는 LIST reference & 지원하지 않는 FETCH 항목 & 읽기 전용 메일함 변경 & 지원하지 않는 플래그 & 없는 메일함 & APPEND 크기 초과 - 문법은 맞지만 처리하지 못했으므로 NO 응답
   * 4. 그 외 오류 - Client 에는 내부 정보 없이 NO
   */
  private void respondToFailure(Session session, String tag, MailServerException exception) {
    switch (exception.getErrorCode()) {
      case TCP_CONNECTION_FAILED, TCP_CONNECTION_TIMEOUT -> throw exception;
      case IMAP_INVALID_SYNTAX, IMAP_UNSUPPORTED_COMMAND, IMAP_INVALID_STATE -> ImapReplyWriter.tagged(session, tag, ImapReplyStatus.BAD, exception.getMessage());
      case IMAP_AUTHENTICATION_FAILED -> {
        log.warn("IMAP 로그인 실패");
        ImapReplyWriter.tagged(session, tag, ImapReplyStatus.NO, exception.getMessage());
      }
      case IMAP_UNSUPPORTED_LIST_REFERENCE, IMAP_UNSUPPORTED_FETCH_ITEM, IMAP_MAILBOX_READ_ONLY, IMAP_UNSUPPORTED_FLAG, MAILBOX_NOT_FOUND, IMAP_APPEND_TOO_LARGE -> ImapReplyWriter.tagged(session, tag, ImapReplyStatus.NO, exception.getMessage());
      default -> {
        GlobalExceptionHandler.handle(exception);
        ImapReplyWriter.tagged(session, tag, ImapReplyStatus.NO, ServerErrorCode.INTERNAL_ERROR.getErrorMessage());
      }
    }
  }

  /**
   * CAPABILITY: 이 서버에서 지원하는 기능을 묻는 명령어
   * - 로그인 전 사용가능
   * C: A1 CAPABILITY
   * S: * CAPABILITY IMAP4rev1
   * S: A1 OK CAPABILITY completed
   */
  private void capability(Session session, ImapCommand command) {
    command.requireArgumentCount(0);
    ImapReplyWriter.untagged(session, ImapConstant.IMAP_CAPABILITY_RESPONSE);
    ImapReplyWriter.completed(session, command);
  }

  /**
   * LOGOUT: C -> S 세션 종료 명령
   * 1. 서버는 {@code * BYE} 로 곧 연결 종료를 알림 (태그 없음)
   * 2. 태그 있는 OK로 명령 완료 알림
   * C: A3 LOGOUT
   * S: * BYE minimail closing connection
   * S: A3 OK LOGOUT completed
   * 서버가 연결 종료
   */
  private void logout(Session session, ImapCommand command) {
    command.requireArgumentCount(0);
    ImapReplyWriter.untagged(session, ImapConstant.IMAP_GOODBYE);
    ImapReplyWriter.completed(session, command);
    imapSessionContext.logout();
    session.close();
  }

  /**
   * LOGIN: 사용자 address, password 로 로그인
   * - NOT_AUTHENTICATED 상태에서만 사용가능
   * - 로그인 성공 시 AUTHENTICATED 상태 변경
   * - 로그인 실패 시 NO 응답
   * C: A4 LOGIN jihoon@minimail.test jihoon
   * S: A4 OK LOGIN completed
   * 실패시 -> S: A4 NO IMAP 로그인에 실패했습니다
   */
  private void login(Session session, ImapCommand command) {
    // NOT_AUTHENTICATED 상태 검증
    imapSessionContext.requireState(ImapSessionState.NOT_AUTHENTICATED);
    // command arguments 개수 검증
    command.requireArgumentCount(2);
    String address = command.arguments().getFirst();
    String password = command.arguments().get(1);

    Member member = memberRepository.findByAddress(address)
      .filter(foundMember -> foundMember.password().equals(password))
      .orElseThrow(() -> new MailServerException(ServerErrorCode.IMAP_AUTHENTICATION_FAILED));

    // 로그인
    imapSessionContext.authenticate(member);
    log.info("IMAP 로그인 성공 address={}", member.address());
    ImapReplyWriter.completed(session, command);
  }
}
