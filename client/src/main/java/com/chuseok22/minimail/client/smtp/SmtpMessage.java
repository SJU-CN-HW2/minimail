package com.chuseok22.minimail.client.smtp;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * from, recipients 는 봉투, 나머지는 본문
 *
 * @author 송성조
 */
public record SmtpMessage(
  String from,
  List<String> recipients,
  String subject,
  List<String> bodyLines
) {

  /**
   * 헤더 + 빈 줄 + 본문, 맨 앞 "." 은 하나 더 붙임 (RFC 5321 4.5.2)
   */
  public List<String> toDataLines() {
    List<String> lines = new ArrayList<>();
    lines.add("From: <" + from + ">");
    lines.add("To: " + String.join(", ", recipients.stream().map(recipient -> "<" + recipient + ">").toList()));
    lines.add("Subject: " + subject);
    lines.add("Date: " + DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now()));
    lines.add("");
    for (String bodyLine : bodyLines) {
      lines.add(bodyLine.startsWith(SmtpClientConstant.DATA_END) ? SmtpClientConstant.DATA_END + bodyLine : bodyLine);
    }
    return lines;
  }
}
