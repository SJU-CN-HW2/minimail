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

  @Override
  public void onConnect(Session session) {
    session.writeLine(OK + " minimail POP3 ready");
  }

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
      case QUIT -> quit(session);
    }
  }

  private boolean isAllowed(Pop3Command command) {
    return switch (command) {
      case USER, PASS -> state == Pop3State.AUTHORIZATION;
      case STAT, LIST, RETR, DELE, RSET, UIDL -> state == Pop3State.TRANSACTION;
      case QUIT -> state == Pop3State.AUTHORIZATION || state == Pop3State.TRANSACTION;
    };
  }

  private void user(Session session, Pop3Request request) {
    pendingAddress = request.requiredArgument();
    session.writeLine(OK + " User accepted");
  }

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

  private void stat(Session session) {
    session.writeLine(OK + " " + maildrop.messageCount() + " " + maildrop.totalOctets());
  }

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

  private void retrieve(Session session, Pop3Request request) {
    Mail mail = maildrop.find(request.messageNumber());
    session.writeLine(OK + " " + mail.sizeOctets() + " octets");
    String message = new String(mail.rawMessage(), StandardCharsets.UTF_8);
    message.lines().forEach(line -> session.writeLine(byteStuff(line)));
    session.writeLine(TERMINATION);
  }

  private String byteStuff(String line) {
    if (line.startsWith(TERMINATION)) {
      return TERMINATION + line;
    }
    return line;
  }

  private void delete(Session session, Pop3Request request) {
    int messageNumber = request.messageNumber();
    maildrop.markDeleted(messageNumber);
    session.writeLine(OK + " message " + messageNumber + " deleted");
  }

  private void reset(Session session) {
    maildrop.resetDeleted();
    session.writeLine(OK + " maildrop has " + maildrop.messageCount() + " messages ("
        + maildrop.totalOctets() + " octets)");
  }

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

  private void quit(Session session) {
    if (state == Pop3State.TRANSACTION) {
      changeState(Pop3State.UPDATE);
      mailStore.deleteMarked(maildrop);
    }
    session.writeLine(OK + " Goodbye");
    session.close();
  }

  private void changeState(Pop3State nextState) {
    log.info("상태 전이. from={} to={}", state, nextState);
    state = nextState;
  }
}
