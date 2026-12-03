package com.chuseok22.minimail.server.imap;

import lombok.experimental.UtilityClass;

@UtilityClass
public class ImapConstant {

  // 태그 없는 응답 접두어
  public static final String IMAP_UNTAGGED = "*";

  // 값이 없음을 뜻하는 IMAP 표기
  public static final String IMAP_NIL = "NIL";

  // LIST 응답의 메일함 속성 - 하위 메일함을 만들 수 없음 / 선택할 수 있는 메일함이 아님
  public static final String IMAP_ATTRIBUTE_NOINFERIORS = "\\Noinferiors";
  public static final String IMAP_ATTRIBUTE_NOSELECT = "\\Noselect";

  // 접속 직후 인사말 본문 - 서버 준비완료, 아직 로그인 전
  public static final String IMAP_GREETING = "OK IMAP4rev1 minimail ready";
  // CAPABILITY 응답 본문 - 확장 기능 없이 IMAP4rev1 만 지원 TODO: 추후 확장 기능 추가
  public static final String IMAP_CAPABILITY_RESPONSE = "CAPABILITY IMAP4rev1";
  // LOGOUT 때 연결을 닫기 전 보내는 응답 본문
  public static final String IMAP_GOODBYE = "BYE minimail closing connection";
}
