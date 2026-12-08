package com.chuseok22.minimail.server.imap.command;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.common.util.StringUtils;
import java.util.Arrays;
import java.util.Locale;

/**
 * IMAP 프로토콜에서 지원하는 명령어 목록 Enum
 *
 * @author 백지훈
 */
public enum ImapCommandType {
  // 서버가 지원하는 기능 목록을 묻는다
  CAPABILITY,
  // 아무 일도 하지 않는다 (연결 유지 확인, 새 메일 알림을 받을 기회)
  NOOP,
  // 세션을 끝내고 연결을 닫는다
  LOGOUT,
  // 메일 주소와 비밀번호로 로그인한다
  LOGIN,
  // 로그인한 회원의 메일함 목록을 조회한다
  LIST,
  // 메일함을 읽기·쓰기 모드로 연다
  SELECT,
  // 메일함을 읽기 전용 모드로 연다
  EXAMINE,
  // 메일함을 열지 않고 메시지 수 등 상태만 조회한다
  STATUS,
  // 메시지 번호로 메일의 플래그, 크기, 본문 등을 가져온다
  FETCH,
  // 메일의 플래그(\Seen, \Deleted)를 바꾼다
  STORE,
  // \Deleted 표시된 메일을 실제로 삭제한다
  EXPUNGE,
  // 선택한 메일함을 닫는다 (읽기·쓰기 모드면 \Deleted 메일도 삭제)
  CLOSE,
  // 메일을 다른 메일함으로 복사한다
  COPY,
  // FETCH, STORE, COPY를 메시지 번호 대신 UID로 실행한다
  UID,
  // 메일 한 통을 메일함에 넣는다 (본문은 literal {n} 으로 받는다)
  APPEND,
  ;

  public static ImapCommandType from(String input) {
    if (StringUtils.isNullOrBlank(input)) {
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }
    String normalizedInput = input.toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
      .filter(commandType -> commandType.name().equals(normalizedInput))
      .findFirst()
      .orElseThrow(() -> new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_COMMAND));
  }
}
