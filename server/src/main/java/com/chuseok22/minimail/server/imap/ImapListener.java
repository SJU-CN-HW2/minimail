package com.chuseok22.minimail.server.imap;

import com.chuseok22.minimail.server.config.ServerConfig;
import com.chuseok22.minimail.server.imap.command.ImapCommandParser;
import com.chuseok22.minimail.server.imap.session.ImapHandler;
import com.chuseok22.minimail.server.imap.session.ImapListExecutor;
import com.chuseok22.minimail.server.imap.session.ImapSelectExecutor;
import com.chuseok22.minimail.server.imap.session.ImapStatusExecutor;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.MemberRepository;
import com.chuseok22.minimail.server.network.ServerProtocol;
import com.chuseok22.minimail.server.network.TcpServer;
import lombok.experimental.UtilityClass;

/**
 * IMAP 리스너
 */
@UtilityClass
public class ImapListener {

  public TcpServer start(ServerConfig serverConfig, MemberRepository memberRepository, MailRepository mailRepository, MailboxRepository mailboxRepository) {
    ImapCommandParser imapCommandParser = new ImapCommandParser();
    ImapListExecutor imapListExecutor = new ImapListExecutor(mailboxRepository);
    ImapSelectExecutor imapSelectExecutor = new ImapSelectExecutor(mailboxRepository, mailRepository);
    ImapStatusExecutor imapStatusExecutor = new ImapStatusExecutor(mailboxRepository, mailRepository);
    TcpServer tcpServer = new TcpServer(
      ServerProtocol.IMAP.name(),
      ServerProtocol.IMAP.port(serverConfig),
      ServerProtocol.IMAP.getReadTimeoutMilliseconds(),
      () -> new ImapHandler(imapCommandParser, memberRepository, imapListExecutor, imapSelectExecutor, imapStatusExecutor)
    );
    tcpServer.start();
    return tcpServer;
  }
}
