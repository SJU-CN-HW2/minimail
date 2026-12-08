package com.chuseok22.minimail.client.smtp;

/**
 * @author 송성조
 */
public record SmtpClientReply(
  int code,
  String line
) {
}
