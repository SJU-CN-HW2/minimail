package com.chuseok22.minimail.server.smtp.session;

/**
 * SMTP 대화 단계 (RFC 5321 3장)
 *
 * @author 송성조
 */
public enum SmtpState {

  // 220 보냄, HELO/EHLO 기다림
  CONNECTED,

  // MAIL FROM 기다림
  GREETED,

  // RCPT TO 기다림
  MAIL_FROM,

  // RCPT TO 추가 또는 DATA 기다림
  RCPT_TO,

  // "." 까지 본문 받는 중임
  DATA
}
