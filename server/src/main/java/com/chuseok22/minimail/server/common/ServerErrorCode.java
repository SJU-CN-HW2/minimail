package com.chuseok22.minimail.server.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @author 백지훈
 * @author 이고은
 */
@Getter
@RequiredArgsConstructor
public enum ServerErrorCode {

  // 공통
  INVALID_REQUEST("잘못된 요청입니다"),
  INTERNAL_ERROR("예상하지 못한 서버 오류가 발생했습니다"),

  // Configuration 오류
  CONFIGURATION_VALUE_MISSING("%s 값이 비어 있습니다"),
  CONFIGURATION_VALUE_NOT_INTEGER("%s 값이 정수가 아닙니다"),
  CONFIGURATION_PORT_OUT_OF_RANGE("%s 값이 포트 범위(%d~%d)를 벗어났습니다"),
  DATABASE_CONNECTION_FAILED("데이터베이스 커넥션 풀을 만들지 못했습니다"),
  DATABASE_MIGRATION_FAILED("데이터베이스 마이그레이션에 실패했습니다"),

  // TCP
  TCP_CONNECTION_FAILED("TCP 연결에 실패했습니다"),
  TCP_CONNECTION_TIMEOUT("TCP 연결이 제한 시간을 넘었습니다"),
  CONNECTION_LIMIT_EXCEEDED("동시 연결 수 제한을 넘어 연결을 거절했습니다"),

  // DB
  DATABASE_QUERY_FAILED("데이터베이스 작업에 실패했습니다"),

  // MailBox
  MAILBOX_NOT_FOUND("메일함을 찾을 수 없습니다"),

  // Mail
  MAIL_NOT_FOUND("메일을 찾을 수 없습니다"),

  // IMAP
  IMAP_INVALID_SYNTAX("IMAP 명령어에 오류가 있습니다"),
  IMAP_UNSUPPORTED_COMMAND("IMAP 에서 지원하지 않는 command 입니다"),
  IMAP_INVALID_STATE("현재 상태에서는 사용할 수 없는 IMAP 명령입니다"),
  IMAP_AUTHENTICATION_FAILED("IMAP 로그인에 실패했습니다"),
  IMAP_UNSUPPORTED_LIST_REFERENCE("LIST 의 reference 인자는 지원하지 않습니다 (빈 문자열만 가능)"),
  IMAP_UNSUPPORTED_FETCH_ITEM("지원하지 않는 FETCH 항목입니다"),
  IMAP_MAILBOX_READ_ONLY("읽기 전용으로 연 메일함은 변경할 수 없습니다"),
  IMAP_UNSUPPORTED_FLAG("지원하지 않는 플래그입니다 (\\Seen, \\Deleted 만 지원합니다)"),
  IMAP_APPEND_TOO_LARGE("APPEND 메일 크기가 제한(10MB)을 넘었습니다"),
  POP3_INVALID_COMMAND("지원하지 않거나 지금 쓸 수 없는 명령입니다"),

  POP3_INVALID_ARGUMENT("명령 인자가 올바르지 않습니다"),

  POP3_AUTHENTICATION_FAILED("로그인에 실패했습니다"),

  POP3_MESSAGE_NOT_FOUND("없거나 이미 삭제 표시된 메일입니다"),
  ;

  private final String errorMessage;
}
