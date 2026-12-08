package com.chuseok22.minimail.server.imap;

import lombok.experimental.UtilityClass;

/**
 * @author 백지훈
 */
@UtilityClass
public class ImapConstant {

  // 태그 없는 응답 접두어
  public static final String IMAP_UNTAGGED = "*";

  // 계속 응답 접두어 - 클라이언트에게 literal 본문을 보내라고 알림
  public static final String IMAP_CONTINUATION = "+";
  public static final String IMAP_CONTINUATION_READY = "Ready for literal data";

  // APPEND 한 번에 받을 수 있는 메일 최대 크기 (10MB)
  public static final long MAXIMUM_APPEND_BYTES = 10L * 1024 * 1024;

  // 값이 없음을 뜻하는 IMAP 표기
  public static final String IMAP_NIL = "NIL";

  // LIST 응답의 메일함 속성 - 하위 메일함을 만들 수 없음 / 선택할 수 있는 메일함이 아님
  public static final String IMAP_ATTRIBUTE_NOINFERIORS = "\\Noinferiors";
  public static final String IMAP_ATTRIBUTE_NOSELECT = "\\Noselect";

  // SELECT·EXAMINE 응답 - 이 서버가 지원하는 플래그, 클라이언트가 영구 변경할 수 있는 플래그
  public static final String IMAP_FLAG_SEEN = "\\Seen";
  public static final String IMAP_FLAG_DELETED = "\\Deleted";
  public static final String IMAP_FLAGS_RESPONSE = "FLAGS (" + IMAP_FLAG_SEEN + " " + IMAP_FLAG_DELETED + ")";
  public static final String IMAP_PERMANENT_FLAGS_READ_WRITE = "(" + IMAP_FLAG_SEEN + " " + IMAP_FLAG_DELETED + ")";
  public static final String IMAP_PERMANENT_FLAGS_READ_ONLY = "()";

  // 태그 있는 OK 응답 앞에 붙이는 응답 코드 - 메일함을 읽기·쓰기 / 읽기 전용으로 열었음
  public static final String IMAP_CODE_READ_WRITE = "READ-WRITE";
  public static final String IMAP_CODE_READ_ONLY = "READ-ONLY";

  // \Recent 상태를 저장하지 않으므로 RECENT 는 항상 0 TODO: \Recent 구현 이슈에서 변경
  public static final int IMAP_RECENT_COUNT = 0;

  // 접속 직후 인사말 본문 - 서버 준비완료, 아직 로그인 전
  public static final String IMAP_GREETING = "OK IMAP4rev1 minimail ready";
  // CAPABILITY 응답 본문 - 확장 기능 없이 IMAP4rev1 만 지원 TODO: 추후 확장 기능 추가
  public static final String IMAP_CAPABILITY_RESPONSE = "CAPABILITY IMAP4rev1";
  // LOGOUT 때 연결을 닫기 전 보내는 응답 본문
  public static final String IMAP_GOODBYE = "BYE minimail closing connection";
}
