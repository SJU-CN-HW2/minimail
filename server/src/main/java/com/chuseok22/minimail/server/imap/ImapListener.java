package com.chuseok22.minimail.server.imap;

import com.chuseok22.minimail.server.config.ServerConfig;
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
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.MemberRepository;
import com.chuseok22.minimail.server.network.ServerProtocol;
import com.chuseok22.minimail.server.network.TcpServer;
import lombok.experimental.UtilityClass;

/**
 * IMAP 리스너
 *
 * @author 백지훈
 */
@UtilityClass
public class ImapListener {

  public TcpServer start(ServerConfig serverConfig, MemberRepository memberRepository, MailRepository mailRepository, MailboxRepository mailboxRepository) {
    ImapCommandParser imapCommandParser = new ImapCommandParser();
    ImapListExecutor imapListExecutor = new ImapListExecutor(mailboxRepository);
    ImapSelectExecutor imapSelectExecutor = new ImapSelectExecutor(mailboxRepository, mailRepository);
    ImapStatusExecutor imapStatusExecutor = new ImapStatusExecutor(mailboxRepository, mailRepository);
    ImapFetchExecutor imapFetchExecutor = new ImapFetchExecutor(mailRepository);
    ImapExpungeExecutor imapExpungeExecutor = new ImapExpungeExecutor(mailRepository);
    ImapCloseExecutor imapCloseExecutor = new ImapCloseExecutor(mailRepository);
    ImapStoreExecutor imapStoreExecutor = new ImapStoreExecutor(mailRepository);
    ImapCopyExecutor imapCopyExecutor = new ImapCopyExecutor(mailboxRepository, mailRepository);
    ImapUidExecutor imapUidExecutor = new ImapUidExecutor(imapFetchExecutor, imapStoreExecutor, imapCopyExecutor);
    ImapAppendExecutor imapAppendExecutor = new ImapAppendExecutor(mailboxRepository, mailRepository);
    ImapNoopExecutor imapNoopExecutor = new ImapNoopExecutor(mailRepository);
    TcpServer tcpServer = new TcpServer(
      ServerProtocol.IMAP.name(),
      ServerProtocol.IMAP.port(serverConfig),
      ServerProtocol.IMAP.getReadTimeoutMilliseconds(),
      () -> new ImapHandler(imapCommandParser, memberRepository, imapListExecutor, imapSelectExecutor, imapStatusExecutor, imapFetchExecutor, imapExpungeExecutor, imapCloseExecutor, imapStoreExecutor, imapCopyExecutor, imapUidExecutor, imapAppendExecutor, imapNoopExecutor)
    );
    tcpServer.start();
    return tcpServer;
  }
}
