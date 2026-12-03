package com.chuseok22.minimail.server.imap.session;

import com.chuseok22.minimail.server.common.GlobalExceptionHandler;
import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.ImapConstant;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.command.ImapCommandParser;
import com.chuseok22.minimail.server.network.ProtocolHandler;
import com.chuseok22.minimail.server.network.Session;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * IMAP 연결 하나 처리
 * IMAP 응답은 두 종류
 * 1. 태그 없는 응답 (*)
 * 2. 태그 있는 응답
 */
@Slf4j
@RequiredArgsConstructor
public class ImapHandler implements ProtocolHandler {

  private final ImapCommandParser imapCommandParser;

  /**
   * 클라이언트 접속 시 가장 먼저 호출됨
   * IMAP은 서버가 먼저 인사말 보냄
   */
  @Override
  public void onConnect(Session session) {
    sendUntagged(session, ImapConstant.IMAP_GREETING);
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
      case NOOP -> noop(session, command);
      case LOGOUT -> logout(session, command);
      // TODO: 명렁이 추가되면 case 추가하여 구현
      default -> throw new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_COMMAND);
    }
  }

  /**
   * 오류를 IMAP 응답으로 번역
   * 1. 소켓 오류 - 연결이 이미 깨졌으므로 응답하지 않고 던짐
   * 2. 문법 오류 & 지원하지 않는 명령 - Client 잘못이므로 BAD 응답
   * 3. 그 외 오류 - Client 에는 내부 정보 없이 NO
   */
  private void respondToFailure(Session session, String tag, MailServerException exception) {
    switch (exception.getErrorCode()) {
      case TCP_CONNECTION_FAILED, TCP_CONNECTION_TIMEOUT -> throw exception;
      case IMAP_INVALID_SYNTAX, IMAP_UNSUPPORTED_COMMAND -> sendTagged(session, tag, ImapConstant.IMAP_STATUS_BAD, exception.getMessage());
      default -> {
        GlobalExceptionHandler.handle(exception);
        sendTagged(session, tag, ImapConstant.IMAP_STATUS_NO, ServerErrorCode.INTERNAL_ERROR.getErrorMessage());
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
    requireNoArguments(command);
    sendUntagged(session, ImapConstant.IMAP_CAPABILITY_RESPONSE);
    sendCompleted(session, command);
  }

  /**
   * NOOP: 아무 일도 하지 않는 명령
   * 1. 연결이 끊기지 않았는지 확인, 서버의 읽기 제한 시간을 늘리는 신호 (keepalive)
   * 2. 서버가 응답하는 김에 메일함의 변화 (새 메일 도착, 다른 곳에서 삭제됨 등) 를 알려줄 수 있음 TODO: 현재는 변화 알림 구현 안되어있음
   * C: A2 NOOP
   * S: A2 OK NOOP completed
   */
  private void noop(Session session, ImapCommand command) {
    requireNoArguments(command);
    sendCompleted(session, command);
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
    requireNoArguments(command);
    sendUntagged(session, ImapConstant.IMAP_GOODBYE);
    sendCompleted(session, command);
    session.close();
  }

  /**
   * arguments 검증
   */
  private void requireNoArguments(ImapCommand command) {
    if (!command.arguments().isEmpty()) {
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }
  }

  /**
   * 명령 성공을 알리는 태그 있는 OK 응답
   * {@code A1 OK CAPABILITY completed}
   */
  private void sendCompleted(Session session, ImapCommand command) {
    sendTagged(session, command.tag(), ImapConstant.IMAP_STATUS_OK, command.commandType().name() + " completed");
  }

  /**
   * 태그 없는 응답 전송
   * {@code * CAPABILITY IMAP4rev1}
   */
  private void sendUntagged(Session session, String text) {
    session.writeLine(ImapConstant.IMAP_UNTAGGED + " " + text);
  }

  /**
   * 태그 있는 응답 전송
   * {@code A1 BAD ...}
   */
  private void sendTagged(Session session, String tag, String status, String text) {
    session.writeLine(tag + " " + status + " " + text);
  }
}
