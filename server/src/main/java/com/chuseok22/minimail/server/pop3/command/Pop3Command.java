package com.chuseok22.minimail.server.pop3.command;

/**
 * @author 이고은
 */
public enum Pop3Command {

  /** 로그인할 메일 주소를 보낸다 */
  USER,

  /** 비밀번호를 보내 로그인한다 */
  PASS,

  /** 남은 메일 개수와 전체 크기를 본다 */
  STAT,

  /** 메일 번호와 크기 목록을 본다 */
  LIST,

  /** 메일 원문을 받는다 */
  RETR,

  /** 메일에 삭제 표시를 한다 */
  DELE,

  /** 이 세션의 삭제 표시를 모두 취소한다 */
  RSET,

  /** 메일 번호와 고유 ID 목록을 본다 */
  UIDL,

  /** 아무 일도 하지 않고 +OK만 받는다 */
  NOOP,

  /** 세션을 끝내고 삭제 표시한 메일을 지운다 */
  QUIT
}
