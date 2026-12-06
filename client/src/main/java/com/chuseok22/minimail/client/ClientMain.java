package com.chuseok22.minimail.client;

import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.config.ClientConfig;
import com.chuseok22.minimail.client.imap.ImapConsole;
import com.chuseok22.minimail.client.smtp.SmtpConsole;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** 클라이언트 진입점. 설정을 읽어 접속 대상을 안내한다. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientMain {

  private static final int FAILURE_EXIT_CODE = 1;

  private static final String MENU_SMTP = "1";
  private static final String MENU_IMAP = "3";
  private static final String MENU_EXIT = "0";

  public static void main(String[] arguments) {
    ClientConfig config;
    try {
      config = ClientConfig.fromEnvironment();
    } catch (MailClientException exception) {
      System.err.println("클라이언트 설정이 올바르지 않습니다: " + exception.getMessage());
      System.exit(FAILURE_EXIT_CODE);
      return;
    }
    System.out.println("접속 대상 서버: " + config.mailServerHost());
    System.out.println("SMTP 포트: " + config.smtpPort());
    System.out.println("POP3 포트: " + config.pop3Port());
    System.out.println("IMAP 포트: " + config.imapPort());

    Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
    while (true) {
      System.out.println();
      System.out.println(MENU_SMTP + ". 메일 보내기 (SMTP)");
      System.out.println(MENU_IMAP + ". 메일함 열기 (IMAP)");
      System.out.println(MENU_EXIT + ". 종료");
      System.out.print("선택: ");
      if (!scanner.hasNextLine()) {
        return;
      }
      String choice = scanner.nextLine().strip();
      try {
        switch (choice) {
          case MENU_SMTP -> new SmtpConsole(scanner).run(config);
          case MENU_IMAP -> new ImapConsole(scanner).run(config);
          case MENU_EXIT -> {
            return;
          }
          default -> System.out.println("없는 메뉴입니다.");
        }
      } catch (MailClientException exception) {
        System.out.println("실패: " + exception.getMessage());
      }
    }
  }
}
