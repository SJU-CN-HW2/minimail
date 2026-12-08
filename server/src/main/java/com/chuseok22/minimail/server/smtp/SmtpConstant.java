package com.chuseok22.minimail.server.smtp;

import lombok.experimental.UtilityClass;

/**
 * @author 송성조
 */
@UtilityClass
public class SmtpConstant {

  // Received 헤더용 도메인
  public static final String SERVER_DOMAIN = "minimail.test";

  public static final String INBOX = "INBOX";

  public static final String FROM_PREFIX = "FROM:";
  public static final String TO_PREFIX = "TO:";

  // 본문 끝 표시, dot-stuffing 판별에도 씀
  public static final String DATA_END = ".";

  // 본문 최대 10MB
  public static final int MAXIMUM_MESSAGE_BYTES = 10 * 1024 * 1024;

  public static final String LINE_TERMINATOR = "\r\n";
}
