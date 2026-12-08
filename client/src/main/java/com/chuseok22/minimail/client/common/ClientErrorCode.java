package com.chuseok22.minimail.client.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 클라이언트 오류의 종류와 오류 메시지 템플릿.
 *
 * <p>오류 문구는 이 enum의 {@code errorMessage}에만 둔다. 템플릿은 {@link String#format} 형식이며,
 * 채울 값은 {@link MailClientException} 생성 시 인자로 넘긴다.
 *
 * @author 백지훈
 * @author 이고은
 * @author 송성조
 */
@Getter
@RequiredArgsConstructor
public enum ClientErrorCode {

  /** 필수 설정 값이 없거나 비어 있는 경우. 인자: 설정 키 이름. */
  CONFIGURATION_VALUE_MISSING("%s 값이 비어 있습니다"),

  /** 정수여야 하는 설정 값이 정수가 아닌 경우. 인자: 설정 키 이름. */
  CONFIGURATION_VALUE_NOT_INTEGER("%s 값이 정수가 아닙니다"),

  /** 포트 설정 값이 허용 범위를 벗어난 경우. 인자: 설정 키 이름, 최소 포트, 최대 포트. */
  CONFIGURATION_PORT_OUT_OF_RANGE("%s 값이 포트 범위(%d~%d)를 벗어났습니다"),

  // POP3
  /** POP3 서버에 연결하지 못했거나 통신 중 연결이 끊긴 경우. */
  POP3_CONNECTION_FAILED("POP3 서버와 통신하지 못했습니다"),

  /** POP3 서버가 +OK 대신 -ERR 등 다른 응답을 보낸 경우. 인자: 서버 응답 한 줄. */
  POP3_ERROR_REPLY("POP3 서버가 요청을 거절했습니다: %s"),

  // 연결
  /** 서버에 연결하지 못했거나 통신 중 연결이 끊긴 경우. */
  SERVER_CONNECTION_FAILED("서버와 통신하지 못했습니다"),

  /** 서버에 접속하지 못한 경우(거부, 접속 제한 시간 초과, 알 수 없는 호스트). 인자: 호스트, 포트. */
  CONNECTION_FAILED("%s:%d 에 접속하지 못했습니다"),

  /** 서버가 연결을 닫은 경우. */
  CONNECTION_CLOSED("서버가 연결을 닫았습니다"),

  /** 응답 제한 시간 안에 서버가 응답하지 않은 경우. 인자: 제한 시간(초). */
  RESPONSE_TIMEOUT("%d초 동안 서버 응답이 없습니다"),

  // 입력
  /** 사용자가 입력한 값이 비었거나 형식이 틀린 경우. 인자: 입력 항목 이름. */
  INVALID_INPUT("%s 입력이 올바르지 않습니다"),

  // SMTP
  /** SMTP 서버가 기대한 응답 코드 대신 다른 응답을 보낸 경우. 인자: 서버 응답 한 줄. */
  SMTP_UNEXPECTED_REPLY("SMTP 서버가 요청을 거절했습니다: %s"),

  // IMAP
  /** 서버의 IMAP 완료 응답을 해석하지 못한 경우. */
  IMAP_RESPONSE_INVALID("서버 응답을 해석하지 못했습니다"),

  /** 직접 입력한 명령에 서버가 literal 본문을 요구(+)한 경우. 본문을 보낼 수 없어 연결을 닫는다. */
  IMAP_CONTINUATION_UNSUPPORTED("직접 입력에서는 literal({n})을 보낼 수 없어 연결을 닫았습니다"),

  // 기타
  /** 위의 어느 오류에도 해당하지 않는 예상 밖의 실패. */
  UNEXPECTED_ERROR("예상하지 못한 오류가 발생했습니다");

  private final String errorMessage;
}
