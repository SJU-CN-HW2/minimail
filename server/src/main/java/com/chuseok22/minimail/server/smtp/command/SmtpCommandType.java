package com.chuseok22.minimail.server.smtp.command;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * SMTP 명령어 (RFC 5321 4.1)
 *
 * @author 송성조
 */
public enum SmtpCommandType {
  // 인사
  HELO,
  EHLO,
  // 발신자
  MAIL,
  // 수신자
  RCPT,
  // 본문 시작
  DATA,
  // 진행 중인 메일을 취소함
  RSET,
  NOOP,
  QUIT,
  ;

  public static Optional<SmtpCommandType> from(String input) {
    String normalizedInput = input.toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
      .filter(commandType -> commandType.name().equals(normalizedInput))
      .findFirst();
  }
}
