package com.chuseok22.minimail.client.smtp;

import lombok.RequiredArgsConstructor;

/**
 * 220 -> EHLO -> MAIL -> RCPT (수신자 수만큼) -> DATA -> 본문 -> "." -> QUIT
 *
 * @author 송성조
 */
@RequiredArgsConstructor
public class SmtpMailSender {

  private final String host;
  private final int port;

  public void send(SmtpMessage message) {
    try (SmtpConnection connection = new SmtpConnection(host, port)) {
      connection.expect(SmtpClientConstant.SERVICE_READY);
      connection.command("EHLO " + SmtpClientConstant.CLIENT_NAME, SmtpClientConstant.OK);

      // 봉투
      connection.command("MAIL FROM:<" + message.from() + ">", SmtpClientConstant.OK);
      for (String recipient : message.recipients()) {
        connection.command("RCPT TO:<" + recipient + ">", SmtpClientConstant.OK);
      }

      // 본문
      connection.command("DATA", SmtpClientConstant.START_MAIL_INPUT);
      for (String line : message.toDataLines()) {
        System.out.println("C: " + line);
        connection.writeLine(line);
      }
      connection.command(SmtpClientConstant.DATA_END, SmtpClientConstant.OK);

      connection.command("QUIT", SmtpClientConstant.CLOSING);
    }
  }
}
