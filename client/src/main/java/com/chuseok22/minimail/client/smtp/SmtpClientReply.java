package com.chuseok22.minimail.client.smtp;

public record SmtpClientReply(
  int code,
  String line
) {
}
