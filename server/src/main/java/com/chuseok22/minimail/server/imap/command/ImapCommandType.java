package com.chuseok22.minimail.server.imap.command;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.common.util.StringUtils;
import java.util.Arrays;
import java.util.Locale;

/**
 * IMAP 프로토콜에서 지원하는 명령어 목록 Enum
 */
public enum ImapCommandType {
  CAPABILITY,
  NOOP,
  LOGOUT,
  LOGIN,
  LIST,
  SELECT,
  EXAMINE,
  STATUS,
  FETCH,
  STORE,
  EXPUNGE,
  CLOSE,
  COPY,
  UID,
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
