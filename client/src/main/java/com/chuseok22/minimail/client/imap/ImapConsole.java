package com.chuseok22.minimail.client.imap;

import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.config.ClientConfig;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import lombok.RequiredArgsConstructor;

/**
 * IMAP 직접 입력 모드. 사용자가 입력한 IMAP 명령을 태그만 붙여 그대로 보내고, 보낸 줄과 받은 줄을 화면에 보여 준다.
 *
 * <pre>
 * a3 SELECT INBOX        (사용자 입력)
 * C: a3 SELECT INBOX
 * S: * 4 EXISTS
 * S: a3 OK [READ-WRITE] SELECT completed
 * </pre>
 *
 * {@code LOGOUT} 응답, 서버의 연결 종료, 입력 끝(EOF)에서 끝난다. 접속 실패와 통신 오류는 {@code MailClientException} 으로 던져
 * 호출한 쪽({@code ClientMain})이 안내한다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class ImapConsole {

  private static final String GUIDE_NOTICE =
      "IMAP 명령을 입력하세요. 태그는 자동으로 붙습니다. 끝내려면 LOGOUT";
  private static final String LOGOUT_COMMAND = "LOGOUT";

  private final Scanner scanner;

  /** 서버에 접속해 입력이 끝나거나 서버가 연결을 닫을 때까지 명령을 주고받는다. */
  public void run(ClientConfig config) {
    ExchangePrinter printer =
        new ExchangePrinter(new PrintStream(System.out, true, StandardCharsets.UTF_8));
    try (ImapConnection connection =
        ImapConnection.open(config.mailServerHost(), config.imapPort())) {
      String greeting = connection.readGreeting();
      printer.printResponse(greeting);
      printer.endExchange();
      if (ImapResponse.isByeLine(greeting)) {
        return;
      }
      printer.printNotice(GUIDE_NOTICE);
      converse(connection, printer);
    }
  }

  private void converse(ImapConnection connection, ExchangePrinter printer) {
    while (scanner.hasNextLine()) {
      String commandText = scanner.nextLine().strip();
      if (commandText.isEmpty()) {
        continue;
      }
      if (exchange(connection, commandText, printer).serverClosing()) {
        return;
      }
    }
    // 입력이 끝났으면 서버에 로그아웃을 알리고 끝낸다
    exchange(connection, LOGOUT_COMMAND, printer);
  }

  /** 명령 하나를 보내고 응답을 받는 동안 줄마다 화면에 보여 준다. */
  public static ImapResponse exchange(
      ImapConnection connection, String commandText, ExchangePrinter printer) {
    printer.printRequest(connection.send(commandText));
    ImapResponse response = connection.readResponse(printer::printResponse);
    printer.endExchange();
    return response;
  }
}
