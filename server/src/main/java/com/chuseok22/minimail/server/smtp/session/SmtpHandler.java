package com.chuseok22.minimail.server.smtp.session;

import com.chuseok22.minimail.server.common.GlobalExceptionHandler;
import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.Mailbox;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.Member;
import com.chuseok22.minimail.server.member.MemberRepository;
import com.chuseok22.minimail.server.network.ProtocolHandler;
import com.chuseok22.minimail.server.network.Session;
import com.chuseok22.minimail.server.smtp.SmtpConstant;
import com.chuseok22.minimail.server.smtp.command.SmtpCommand;
import com.chuseok22.minimail.server.smtp.command.SmtpCommandParser;
import com.chuseok22.minimail.server.smtp.reply.SmtpReply;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * SMTP 연결 하나를 처리함
 *
 * @author 송성조
 */
@Slf4j
@RequiredArgsConstructor
public class SmtpHandler implements ProtocolHandler {

  private final SmtpCommandParser smtpCommandParser;
  private final MemberRepository memberRepository;
  private final MailboxRepository mailboxRepository;
  private final MailRepository mailRepository;
  private final SmtpSessionContext smtpSessionContext = new SmtpSessionContext();

  /**
   * 서버가 먼저 인사함 (220)
   */
  @Override
  public void onConnect(Session session) {
    reply(session, SmtpReply.SERVICE_READY);
  }

  /**
   * DATA 상태면 본문으로, 아니면 명령으로 처리함
   */
  @Override
  public void onLine(Session session, String line) {
    if (smtpSessionContext.isState(SmtpState.DATA)) {
      receiveDataLine(session, line);
      return;
    }
    Optional<SmtpCommand> command = smtpCommandParser.parse(line);
    if (command.isEmpty()) {
      reply(session, SmtpReply.SYNTAX_ERROR);
      return;
    }
    execute(session, command.get());
  }

  private void execute(Session session, SmtpCommand command) {
    switch (command.commandType()) {
      case HELO, EHLO -> hello(session, command);
      case MAIL -> mail(session, command);
      case RCPT -> recipient(session, command);
      case DATA -> data(session, command);
      case RSET -> reset(session);
      case NOOP -> reply(session, SmtpReply.OK);
      case QUIT -> quit(session);
    }
  }

  private void hello(Session session, SmtpCommand command) {
    if (!command.hasArgument()) {
      reply(session, SmtpReply.PARAMETER_ERROR);
      return;
    }
    smtpSessionContext.greet(command.argument());
    reply(session, SmtpReply.HELLO);
  }

  /**
   * MAIL FROM: 인사 후에만 가능함
   */
  private void mail(Session session, SmtpCommand command) {
    if (!smtpSessionContext.isState(SmtpState.GREETED)) {
      reply(session, SmtpReply.BAD_SEQUENCE);
      return;
    }
    Optional<String> reversePath = smtpCommandParser.extractPath(command.argument(), SmtpConstant.FROM_PREFIX);
    if (reversePath.isEmpty()) {
      reply(session, SmtpReply.PARAMETER_ERROR);
      return;
    }
    smtpSessionContext.startMail(reversePath.get());
    reply(session, SmtpReply.OK);
  }

  /**
   * RCPT TO: 여러 번 가능함, 회원이 아니면 550
   */
  private void recipient(Session session, SmtpCommand command) {
    if (!smtpSessionContext.isState(SmtpState.MAIL_FROM, SmtpState.RCPT_TO)) {
      reply(session, SmtpReply.BAD_SEQUENCE);
      return;
    }
    Optional<String> forwardPath = smtpCommandParser.extractPath(command.argument(), SmtpConstant.TO_PREFIX);
    if (forwardPath.isEmpty() || !smtpCommandParser.isAddress(forwardPath.get())) {
      reply(session, SmtpReply.PARAMETER_ERROR);
      return;
    }
    Optional<Member> recipient = memberRepository.findByAddress(forwardPath.get());
    if (recipient.isEmpty()) {
      reply(session, SmtpReply.MAILBOX_UNAVAILABLE);
      return;
    }
    smtpSessionContext.addRecipient(recipient.get());
    reply(session, SmtpReply.OK);
  }

  /**
   * DATA: 수신자가 있어야 가능함
   * C: DATA  S: 354
   */
  private void data(Session session, SmtpCommand command) {
    if (!smtpSessionContext.isState(SmtpState.RCPT_TO)) {
      reply(session, SmtpReply.BAD_SEQUENCE);
      return;
    }
    if (command.hasArgument()) {
      reply(session, SmtpReply.PARAMETER_ERROR);
      return;
    }
    smtpSessionContext.startData();
    reply(session, SmtpReply.START_MAIL_INPUT);
  }

  /**
   * "." 이면 본문 끝임, 맨 앞 "." 은 하나 제거함 (RFC 5321 4.5.2)
   * e.g. "..abc" -> ".abc"
   */
  private void receiveDataLine(Session session, String line) {
    if (line.equals(SmtpConstant.DATA_END)) {
      finishData(session);
      return;
    }
    String unstuffedLine = line.startsWith(SmtpConstant.DATA_END) ? line.substring(1) : line;
    smtpSessionContext.appendLine(unstuffedLine);
  }

  /**
   * 크기 초과면 552, 아니면 저장함. 끝나면 초기화함
   */
  private void finishData(Session session) {
    try {
      if (smtpSessionContext.isMessageTooLarge()) {
        log.info("SMTP 본문 크기 제한 초과 from={}", smtpSessionContext.getReversePath());
        reply(session, SmtpReply.EXCEEDED_STORAGE);
        return;
      }
      deliver(session);
    } finally {
      smtpSessionContext.reset();
    }
  }

  /**
   * 수신자마다 INBOX 에 저장함, 실패하면 451
   */
  private void deliver(Session session) {
    try {
      byte[] rawMessage = buildRawMessage();
      for (Member recipient : smtpSessionContext.getRecipients()) {
        Mailbox inbox = mailboxRepository.findByMemberIdAndName(recipient.id(), SmtpConstant.INBOX)
          .orElseThrow(() -> new MailServerException(ServerErrorCode.MAILBOX_NOT_FOUND));
        mailRepository.insert(inbox.id(), rawMessage);
        log.info("SMTP 메일 저장 완료 from={}, to={}", smtpSessionContext.getReversePath(), recipient.address());
      }
      reply(session, SmtpReply.OK);
    } catch (RuntimeException exception) {
      GlobalExceptionHandler.handle(exception);
      reply(session, SmtpReply.LOCAL_ERROR);
    }
  }

  /**
   * Return-Path, Received 헤더를 본문 앞에 붙임
   */
  private byte[] buildRawMessage() {
    String returnPath = "Return-Path: <" + smtpSessionContext.getReversePath() + ">" + SmtpConstant.LINE_TERMINATOR;
    String received = "Received: from " + smtpSessionContext.getClientName()
      + " by " + SmtpConstant.SERVER_DOMAIN
      + "; " + DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now())
      + SmtpConstant.LINE_TERMINATOR;
    ByteArrayOutputStream rawMessage = new ByteArrayOutputStream();
    rawMessage.writeBytes((returnPath + received).getBytes(StandardCharsets.UTF_8));
    rawMessage.writeBytes(smtpSessionContext.getMessage());
    return rawMessage.toByteArray();
  }

  private void reset(Session session) {
    smtpSessionContext.reset();
    reply(session, SmtpReply.OK);
  }

  private void quit(Session session) {
    reply(session, SmtpReply.CLOSING);
    session.close();
  }

  private void reply(Session session, SmtpReply smtpReply) {
    session.writeLine(smtpReply.toLine());
  }
}
