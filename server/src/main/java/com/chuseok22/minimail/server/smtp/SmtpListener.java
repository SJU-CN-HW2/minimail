package com.chuseok22.minimail.server.smtp;

import com.chuseok22.minimail.server.common.ServerConstants;
import com.chuseok22.minimail.server.config.ServerConfig;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.MemberRepository;
import com.chuseok22.minimail.server.network.TcpServer;
import com.chuseok22.minimail.server.smtp.command.SmtpCommandParser;
import com.chuseok22.minimail.server.smtp.session.SmtpHandler;
import lombok.experimental.UtilityClass;

/**
 * @author 송성조
 */
@UtilityClass
public class SmtpListener {

  private static final String PROTOCOL_NAME = "SMTP";

  public TcpServer start(ServerConfig serverConfig, MemberRepository memberRepository,
    MailboxRepository mailboxRepository, MailRepository mailRepository) {
    SmtpCommandParser smtpCommandParser = new SmtpCommandParser();
    TcpServer tcpServer = new TcpServer(
      PROTOCOL_NAME,
      serverConfig.smtpPort(),
      ServerConstants.SMTP_READ_TIMEOUT_MILLISECONDS,
      () -> new SmtpHandler(smtpCommandParser, memberRepository, mailboxRepository, mailRepository)
    );
    tcpServer.start();
    return tcpServer;
  }
}
