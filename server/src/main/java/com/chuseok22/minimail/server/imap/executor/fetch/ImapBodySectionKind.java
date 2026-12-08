package com.chuseok22.minimail.server.imap.executor.fetch;

/**
 * FETCH 본문 섹션 종류 (RFC 3501 6.4.5)
 *
 * @author 백지훈
 */
public enum ImapBodySectionKind {
  // BODY[] - 원문 전체
  FULL,
  // BODY[HEADER] - 헤더와 그 뒤 빈 줄
  HEADER,
  // BODY[TEXT] - 빈 줄 뒤 본문
  TEXT,
  // BODY[HEADER.FIELDS (이름 ...)] - 이름이 일치하는 헤더 줄과 빈 줄
  HEADER_FIELDS,
}
