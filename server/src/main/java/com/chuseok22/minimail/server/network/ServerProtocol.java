package com.chuseok22.minimail.server.network;

import com.chuseok22.minimail.server.common.ServerConstants;
import com.chuseok22.minimail.server.config.ServerConfig;
import java.util.function.ToIntFunction;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @author 백지훈
 */
@Getter
@RequiredArgsConstructor
public enum ServerProtocol {

  SMTP(ServerConstants.SMTP_READ_TIMEOUT_MILLISECONDS, ServerConfig::smtpPort),
  POP3(ServerConstants.POP3_READ_TIMEOUT_MILLISECONDS, ServerConfig::pop3Port),
  IMAP(ServerConstants.IMAP_READ_TIMEOUT_MILLISECONDS, ServerConfig::imapPort),
  ;

  private final int readTimeoutMilliseconds;
  private final ToIntFunction<ServerConfig> portSelector;

  public int port(ServerConfig serverConfig) {
    return portSelector.applyAsInt(serverConfig);
  }
}
