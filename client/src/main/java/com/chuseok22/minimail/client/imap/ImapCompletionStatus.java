package com.chuseok22.minimail.client.imap;

/**
 * 태그가 붙은 IMAP 완료 응답의 결과. 서버가 {@code a1 OK ...} 처럼 태그 다음에 보내는 단어다.
 *
 * @author 백지훈
 */
public enum ImapCompletionStatus {
  OK,
  NO,
  BAD
}
