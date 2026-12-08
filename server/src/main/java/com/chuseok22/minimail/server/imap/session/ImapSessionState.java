package com.chuseok22.minimail.server.imap.session;

/**
 * @author 백지훈
 */
public enum ImapSessionState {
  // 로그인 전 - CAPABILITY, NOOP, LOGOUT, LOGIN 만 사용가능
  NOT_AUTHENTICATED,
  // 로그인 후 - 메일함 선택 전
  AUTHENTICATED,
  // SELECT, EXAMINE 으로 메일함 선택 후
  SELECTED,
  // LOGOUT 후 연결이 끊기는 중
  LOGOUT,
  ;
}
