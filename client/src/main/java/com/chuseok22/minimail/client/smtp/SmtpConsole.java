package com.chuseok22.minimail.client.smtp;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.config.ClientConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import lombok.RequiredArgsConstructor;

/**
 * 콘솔에서 입력받아 SMTP 로 보냄
 *
 * @author 송성조
 */
@RequiredArgsConstructor
public class SmtpConsole {

  private static final String RECIPIENT_SEPARATOR = ",";

  private final Scanner scanner;

  public void run(ClientConfig config) {
    SmtpMessage message = readMessage();
    new SmtpMailSender(config.mailServerHost(), config.smtpPort()).send(message);
    System.out.println("메일을 보냈습니다.");
  }

  private SmtpMessage readMessage() {
    String from = readRequired("보내는 사람");
    List<String> recipients = Arrays.stream(readRequired("받는 사람(여러 명은 쉼표로 구분)").split(RECIPIENT_SEPARATOR))
      .map(String::strip)
      .filter(recipient -> !recipient.isEmpty())
      .toList();
    if (recipients.isEmpty()) {
      throw new MailClientException(ClientErrorCode.INVALID_INPUT, "받는 사람");
    }
    String subject = readRequired("제목");

    System.out.println("본문 (마지막에 \".\" 한 줄 입력):");
    List<String> bodyLines = new ArrayList<>();
    String line = scanner.nextLine();
    while (!line.equals(SmtpClientConstant.DATA_END)) {
      bodyLines.add(line);
      line = scanner.nextLine();
    }
    return new SmtpMessage(from, recipients, subject, bodyLines);
  }

  private String readRequired(String name) {
    System.out.print(name + ": ");
    String value = scanner.nextLine().strip();
    if (value.isEmpty()) {
      throw new MailClientException(ClientErrorCode.INVALID_INPUT, name);
    }
    return value;
  }
}
