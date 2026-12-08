package com.chuseok22.minimail.server.pop3;

import com.chuseok22.minimail.server.common.ServerConstants;
import com.chuseok22.minimail.server.config.ServerConfig;
import com.chuseok22.minimail.server.database.TransactionManager;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.MemberRepository;
import com.chuseok22.minimail.server.network.TcpServer;
import com.chuseok22.minimail.server.pop3.session.Pop3Handler;
import com.chuseok22.minimail.server.pop3.session.Pop3MailStore;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @author 이고은
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Pop3Listener {

  private static final String PROTOCOL_NAME = "POP3";

  public static TcpServer start(ServerConfig config, MemberRepository memberRepository, MailboxRepository mailboxRepository, MailRepository mailRepository, TransactionManager transactionManager) {
    Pop3MailStore mailStore = new Pop3MailStore(memberRepository, mailboxRepository, mailRepository, transactionManager);
    TcpServer tcpServer = new TcpServer(PROTOCOL_NAME, config.pop3Port(),
        ServerConstants.POP3_READ_TIMEOUT_MILLISECONDS, () -> new Pop3Handler(mailStore));
    tcpServer.start();
    return tcpServer;
  }
}
