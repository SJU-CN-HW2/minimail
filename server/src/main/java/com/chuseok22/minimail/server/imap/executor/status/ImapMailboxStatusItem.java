package com.chuseok22.minimail.server.imap.executor.status;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.common.util.StringUtils;
import java.util.Arrays;
import java.util.Locale;

/**
 * STATUS 명령으로 조회할 수 있는 항목 Enum (RFC 3501 6.3.10)
 *
 * @author 백지훈
 */
public enum ImapMailboxStatusItem {
  // 메일함의 메시지 수
  MESSAGES,
  // \Recent 플래그가 있는 메시지 수
  RECENT,
  // 다음에 발급될 UID
  UIDNEXT,
  // 메일함의 UID 유효성 값
  UIDVALIDITY,
  // \Seen 플래그가 없는 메시지 수
  UNSEEN,
  ;

  public static ImapMailboxStatusItem from(String input) {
    if (StringUtils.isNullOrBlank(input)) {
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }
    String normalizedInput = input.toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
      .filter(statusItem -> statusItem.name().equals(normalizedInput))
      .findFirst()
      .orElseThrow(() -> new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX));
  }
}
