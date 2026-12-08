package com.chuseok22.minimail.server.imap.reply;

/**
 * @author 백지훈
 */
public enum ImapReplyStatus {
  // 성공
  OK,
  // 문법은 맞지만 처리하지 못함 (비밀번호 틀림, 서버 내부 오류)
  NO,
  // 명령 자체가 잘못됨 (문법 오류, 모르는 명령, 현 상태에서 사용 불가능한 명령)
  BAD,
  ;
}
