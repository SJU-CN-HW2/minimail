package com.chuseok22.minimail.server.pop3.session;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.network.ProtocolHandler;
import com.chuseok22.minimail.server.network.Session;
import com.chuseok22.minimail.server.pop3.command.Pop3Command;
import com.chuseok22.minimail.server.pop3.command.Pop3Request;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * POP3 연결 하나 처리
 * 응답은 +OK(성공) / -ERR(실패)로 시작
 * 여러 줄 응답(LIST, RETR, UIDL)은 "." 한 줄로 끝남
 *
 * @author 이고은
 */
@Slf4j
@RequiredArgsConstructor
public class Pop3Handler implements ProtocolHandler {

  private static final String OK = "+OK";
  private static final String ERROR = "-ERR";
  private static final String TERMINATION = ".";

  private final Pop3MailStore mailStore;
  private Pop3State state = Pop3State.AUTHORIZATION;
  private String pendingAddress;
  private Pop3Maildrop maildrop;

  /**
   * 클라이언트 접속 시 서버가 먼저 인사
   * S: +OK minimail POP3 ready
   */
  @Override
  public void onConnect(Session session) {
    session.writeLine(OK + " minimail POP3 ready");
  }

  /**
   * 클라이언트가 보낸 한 줄 처리
   * POP3 오류는 -ERR로 응답, 그 외 오류는 TcpServer가 로그 후 연결 종료
   */
  @Override
  public void onLine(Session session, String line) {
    try {
      handle(session, Pop3Request.parse(line));
    } catch (MailServerException exception) {
      switch (exception.getErrorCode()) {
        case POP3_INVALID_COMMAND, POP3_INVALID_ARGUMENT, POP3_AUTHENTICATION_FAILED, POP3_MESSAGE_NOT_FOUND -> session.writeLine(ERROR + " " + exception.getMessage());
        default -> throw exception;
      }
    }
  }

  /**
   * 현재 상태에서 쓸 수 있는 명령인지 확인 후 명령별 함수로 분기
   */
  private void handle(Session session, Pop3Request request) {
    if (!isAllowed(request.command())) {
      throw new MailServerException(ServerErrorCode.POP3_INVALID_COMMAND);
    }
    switch (request.command()) {
      case USER -> user(session, request);
      case PASS -> pass(session, request);
      case STAT -> stat(session);
      case LIST -> list(session, request);
      case RETR -> retrieve(session, request);
      case DELE -> delete(session, request);
      case RSET -> reset(session);
      case UIDL -> uniqueIdListing(session, request);
      case NOOP -> noop(session);
      case QUIT -> quit(session);
    }
  }

  /**
   * 상태별 사용 가능 명령
   * - AUTHORIZATION(로그인 전): USER, PASS, QUIT
   * - TRANSACTION(로그인 후): STAT, LIST, RETR, DELE, RSET, UIDL, NOOP, QUIT
   */
  private boolean isAllowed(Pop3Command command) {
    return switch (command) {
      case USER, PASS -> state == Pop3State.AUTHORIZATION;
      case STAT, LIST, RETR, DELE, RSET, UIDL, NOOP -> state == Pop3State.TRANSACTION;
      case QUIT -> state == Pop3State.AUTHORIZATION || state == Pop3State.TRANSACTION;
    };
  }

  /**
   * USER: 로그인할 주소를 PASS가 올 때까지 기억
   * C: USER koeun@minimail.test
   * S: +OK User accepted
   */
  private void user(Session session, Pop3Request request) {
    pendingAddress = request.requiredArgument();
    session.writeLine(OK + " User accepted");
  }

  /**
   * PASS: 주소·비밀번호 확인 후 INBOX 메일을 읽어 오고 TRANSACTION 상태로 변경
   * C: PASS koeun
   * S: +OK Authentication successful
   * 실패시 -> S: -ERR 로그인에 실패했습니다
   */
  private void pass(Session session, Pop3Request request) {
    String password = request.requiredArgument();
    if (pendingAddress == null) {
      throw new MailServerException(ServerErrorCode.POP3_AUTHENTICATION_FAILED);
    }
    String address = pendingAddress;
    pendingAddress = null;
    maildrop = mailStore.openMaildrop(address, password);
    changeState(Pop3State.TRANSACTION);
    session.writeLine(OK + " Authentication successful");
  }

  /**
   * STAT: 남은 메일 개수와 크기 합
   * C: STAT
   * S: +OK 2 180
   */
  private void stat(Session session) {
    session.writeLine(OK + " " + maildrop.messageCount() + " " + maildrop.totalOctets());
  }

  /**
   * LIST: 메일 번호별 크기
   * C: LIST
   * S: +OK 2 messages
   * S: 1 100
   * S: 2 80
   * S: .
   * C: LIST 2
   * S: +OK 2 80
   */
  private void list(Session session, Pop3Request request) {
    if (request.hasArgument()) {
      int messageNumber = request.messageNumber();
      session.writeLine(OK + " " + messageNumber + " " + maildrop.find(messageNumber).sizeOctets());
      return;
    }
    session.writeLine(OK + " " + maildrop.messageCount() + " messages");
    for (int messageNumber : maildrop.visibleMessageNumbers()) {
      session.writeLine(messageNumber + " " + maildrop.find(messageNumber).sizeOctets());
    }
    session.writeLine(TERMINATION);
  }

  /**
   * RETR: 메일 원문 전송 (읽음 표시는 바꾸지 않음)
   * C: RETR 1
   * S: +OK 100 octets
   * S: (메일 원문)
   * S: .
   */
  private void retrieve(Session session, Pop3Request request) {
    Mail mail = maildrop.find(request.messageNumber());
    session.writeLine(OK + " " + mail.sizeOctets() + " octets");
    String message = new String(mail.rawMessage(), StandardCharsets.UTF_8);
    message.lines().forEach(line -> session.writeLine(byteStuff(line)));
    session.writeLine(TERMINATION);
  }

  /**
   * "."으로 시작하는 본문 줄은 ".."으로 보냄 (끝 표시와 구분)
   */
  private String byteStuff(String line) {
    if (line.startsWith(TERMINATION)) {
      return TERMINATION + line;
    }
    return line;
  }

  /**
   * DELE: 삭제 표시만 함, 실제 삭제는 QUIT 때
   * C: DELE 1
   * S: +OK message 1 deleted
   */
  private void delete(Session session, Pop3Request request) {
    int messageNumber = request.messageNumber();
    maildrop.markDeleted(messageNumber);
    session.writeLine(OK + " message " + messageNumber + " deleted");
  }

  /**
   * RSET: 이 세션의 삭제 표시 전부 취소
   * C: RSET
   * S: +OK maildrop has 2 messages (180 octets)
   */
  private void reset(Session session) {
    maildrop.resetDeleted();
    session.writeLine(OK + " maildrop has " + maildrop.messageCount() + " messages ("
        + maildrop.totalOctets() + " octets)");
  }

  /**
   * UIDL: 메일 번호별 고유 ID
   * C: UIDL
   * S: +OK
   * S: 1 101
   * S: 2 102
   * S: .
   * C: UIDL 2
   * S: +OK 2 102
   */
  private void uniqueIdListing(Session session, Pop3Request request) {
    if (request.hasArgument()) {
      int messageNumber = request.messageNumber();
      session.writeLine(OK + " " + messageNumber + " " + maildrop.find(messageNumber).uid());
      return;
    }
    session.writeLine(OK);
    for (int messageNumber : maildrop.visibleMessageNumbers()) {
      session.writeLine(messageNumber + " " + maildrop.find(messageNumber).uid());
    }
    session.writeLine(TERMINATION);
  }

  /**
   * NOOP: 아무 일도 하지 않음 (연결이 살아 있는지 확인용)
   * C: NOOP
   * S: +OK
   */
  private void noop(Session session) {
    session.writeLine(OK);
  }

  /**
   * QUIT:로그인 상태면 UPDATE로 바꾸고 삭제 표시한 메일을 지운 뒤 연결 종료
   * C: QUIT
   * S: +OK Goodbye
   */
  private void quit(Session session) {
    if (state == Pop3State.TRANSACTION) {
      changeState(Pop3State.UPDATE);
      mailStore.deleteMarked(maildrop);
    }
    session.writeLine(OK + " Goodbye");
    session.close();
  }

  /**
   * 상태 변경 + 로그
   */
  private void changeState(Pop3State nextState) {
    log.info("상태 전이. from={} to={}", state, nextState);
    state = nextState;
  }
}
