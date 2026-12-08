package com.chuseok22.minimail.client.smtp;

import lombok.experimental.UtilityClass;

/**
 * @author 송성조
 */
@UtilityClass
public class SmtpClientConstant {

  public static final String CLIENT_NAME = "minimail-client";

  public static final int READ_TIMEOUT_MILLISECONDS = 30_000;

  // 서버 응답 코드 (RFC 5321 4.2)
  public static final int SERVICE_READY = 220;
  public static final int CLOSING = 221;
  public static final int OK = 250;
  public static final int START_MAIL_INPUT = 354;

  // "250-..." 여러 줄 응답 판별
  public static final int REPLY_CODE_LENGTH = 3;
  public static final char CONTINUATION_MARK = '-';

  public static final String DATA_END = ".";

  public static final String LINE_TERMINATOR = "\r\n";
}
