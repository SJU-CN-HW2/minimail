package com.chuseok22.minimail.client;

import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.config.ClientConfig;
import com.chuseok22.minimail.client.demo.DemoRunner;
import com.chuseok22.minimail.client.demo.ImapDemo;
import com.chuseok22.minimail.client.demo.Pop3Demo;
import com.chuseok22.minimail.client.demo.SmtpDemo;
import com.chuseok22.minimail.client.imap.ImapConsole;
import com.chuseok22.minimail.client.mymailbox.MyMailboxConsole;
import com.chuseok22.minimail.client.pop3.Pop3Console;
import com.chuseok22.minimail.client.smtp.SmtpConsole;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 클라이언트 진입점. 설정을 읽어 접속 대상을 안내한다.
 *
 * <p>컴퓨터네트워크 과제2 2조, 팀원 백지훈 · 송성조 · 이고은
 *
 * @author 백지훈
 * @author 송성조
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ClientMain {

  private static final int FAILURE_EXIT_CODE = 1;

  private static final String MENU_SMTP = "1";
  private static final String MENU_POP3 = "2";
  private static final String MENU_IMAP = "3";
  private static final String MENU_DEMO = "4";
  private static final String MENU_MY_MAILBOX = "5";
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
      System.out.println(MENU_POP3 + ". 메일 받기 (POP3)");
      System.out.println(MENU_IMAP + ". 메일함 열기 (IMAP)");
      System.out.println(MENU_DEMO + ". 전체 시연 (SMTP → POP3 → IMAP)");
      System.out.println(MENU_MY_MAILBOX + ". 내 메일함");
      System.out.println(MENU_EXIT + ". 종료");
      System.out.print("선택: ");
      if (!scanner.hasNextLine()) {
        return;
      }
      String choice = scanner.nextLine().strip();
      try {
        switch (choice) {
          case MENU_SMTP -> new SmtpConsole(scanner).run(config);
          case MENU_POP3 -> new Pop3Console(scanner).run(config);
          case MENU_IMAP -> new ImapConsole(scanner).run(config);
          case MENU_DEMO -> runDemo(scanner, config);
          case MENU_MY_MAILBOX -> new MyMailboxConsole(scanner).run(config);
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

  /** SMTP, POP3, IMAP 시연을 차례로 실행한다. */
  private static void runDemo(Scanner scanner, ClientConfig config) {
    ExchangePrinter printer =
        new ExchangePrinter(new PrintStream(System.out, true, StandardCharsets.UTF_8));
    new DemoRunner(scanner, printer)
        .runAll(
            List.of(
                new SmtpDemo(config, printer),
                new Pop3Demo(config, printer),
                new ImapDemo(config, printer)));
  }
}
