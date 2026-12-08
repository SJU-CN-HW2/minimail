package com.chuseok22.minimail.server.imap.executor.store;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import java.util.Arrays;
import java.util.Locale;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * STORE 명령이 플래그를 바꾸는 방식 Enum (RFC 3501 6.4.6)
 * ex) 메일에 \Seen 이 있고 \Deleted 가 없을 때 (\Deleted) 를 지정하면
 * FLAGS (\Deleted) -> \Deleted 만 남음 / +FLAGS (\Deleted) -> \Seen \Deleted / -FLAGS (\Deleted) -> \Seen 그대로
 *
 * @author 백지훈
 */
@Getter
@RequiredArgsConstructor
public enum ImapFlagUpdateMode {
  // 지정한 플래그로 통째로 바꿈 - 지정하지 않은 플래그는 해제
  REPLACE("FLAGS"),
  // 지정한 플래그를 추가 - 나머지는 그대로
  ADD("+FLAGS"),
  // 지정한 플래그를 뺌 - 나머지는 그대로
  REMOVE("-FLAGS"),
  ;

  // 프로토콜 표기
  private final String token;

  public static ImapFlagUpdateMode from(String input) {
    String normalizedInput = input.toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
      .filter(updateMode -> updateMode.token.equals(normalizedInput))
      .findFirst()
      .orElseThrow(() -> new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX));
  }

  /**
   * 플래그 하나의 새 값 계산 - 현재 값과 요청에 포함됐는지 여부로 결정
   */
  public boolean apply(boolean current, boolean requested) {
    return switch (this) {
      case REPLACE -> requested;
      case ADD -> current || requested;
      case REMOVE -> current && !requested;
    };
  }
}
