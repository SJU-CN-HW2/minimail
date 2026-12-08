package com.chuseok22.minimail.server.imap.executor.fetch;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import java.util.Arrays;
import java.util.Locale;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FETCH 명령으로 가져올 수 있는 데이터 항목 Enum (RFC 3501 6.4.5)
 * 지원하지 않는 항목 (ENVELOPE, BODYSTRUCTURE 등)은 NO 응답
 *
 * @author 백지훈
 */
@Getter
@RequiredArgsConstructor
public enum ImapFetchDataItem {
  // 메일의 플래그 ex) (\Seen \Deleted)
  FLAGS("FLAGS"),
  // 메일의 UID
  UID("UID"),
  // 서버가 메일을 받은 시각
  INTERNALDATE("INTERNALDATE"),
  // 메일 전체 크기 (바이트)
  RFC822_SIZE("RFC822.SIZE"),
  ;

  // 프로토콜 표기 - 이름에 . 이 들어가는 항목이 있어 enum 이름과 따로 둠
  private final String token;

  public static ImapFetchDataItem from(String input) {
    String normalizedInput = input.toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
      .filter(fetchDataItem -> fetchDataItem.token.equals(normalizedInput))
      .findFirst()
      .orElseThrow(() -> new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_FETCH_ITEM));
  }
}
