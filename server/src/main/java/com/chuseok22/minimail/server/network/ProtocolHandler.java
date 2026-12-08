package com.chuseok22.minimail.server.network;

/**
 * @author 이고은
 */
public interface ProtocolHandler {
  void onConnect(Session session);
  void onLine(Session session, String line);
  default void onDisconnect(Session session) {}
}
