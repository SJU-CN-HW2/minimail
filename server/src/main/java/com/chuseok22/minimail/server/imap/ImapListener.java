package com.chuseok22.minimail.server.imap;

import com.chuseok22.minimail.server.config.ServerConfig;
import com.chuseok22.minimail.server.imap.command.ImapCommandParser;
import com.chuseok22.minimail.server.imap.session.ImapHandler;
import com.chuseok22.minimail.server.member.MemberRepository;
import com.chuseok22.minimail.server.network.ServerProtocol;
import com.chuseok22.minimail.server.network.TcpServer;
import lombok.experimental.UtilityClass;

/**
 * IMAP 리스너
 */
@UtilityClass
public class ImapListener {

  public TcpServer start(ServerConfig serverConfig, MemberRepository memberRepository) {
    ImapCommandParser imapCommandParser = new ImapCommandParser();
    TcpServer tcpServer = new TcpServer(
      ServerProtocol.IMAP.name(),
      ServerProtocol.IMAP.port(serverConfig),
      ServerProtocol.IMAP.getReadTimeoutMilliseconds(),
      () -> new ImapHandler(imapCommandParser, memberRepository)
    );
    tcpServer.start();
    return tcpServer;
  }
}
