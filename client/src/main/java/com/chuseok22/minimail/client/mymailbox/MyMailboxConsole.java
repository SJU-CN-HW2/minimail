package com.chuseok22.minimail.client.mymailbox;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.common.SeedAccount;
import com.chuseok22.minimail.client.config.ClientConfig;
import com.chuseok22.minimail.client.imap.ImapCompletionStatus;
import com.chuseok22.minimail.client.imap.ImapConnection;
import com.chuseok22.minimail.client.imap.ImapConsole;
import com.chuseok22.minimail.client.imap.ImapResponse;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Scanner;
import java.util.Set;
import lombok.RequiredArgsConstructor;

/**
 * 내 메일함. 계정을 고르면 IMAP 연결을 열어 로그인하고, 로그아웃까지 그 연결을 유지하며 메뉴에서 동작을 고르게 한다.
 *
 * <p>SMTP·POP3 실패는 각 화면이 안내하고 끝낸다. IMAP 연결이 끊기면 안내 후 메인 메뉴로 돌아가고, 그 밖의 IMAP 오류는 안내 후
 * 메뉴를 다시 보인다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class MyMailboxConsole {

  // IMAP 연결 자체가 끊겨 더 쓸 수 없는 오류
  private static final Set<ClientErrorCode> CONNECTION_LOST_ERRORS =
      Set.of(
          ClientErrorCode.CONNECTION_CLOSED,
          ClientErrorCode.SERVER_CONNECTION_FAILED,
          ClientErrorCode.RESPONSE_TIMEOUT,
          ClientErrorCode.IMAP_CONTINUATION_UNSUPPORTED);

  private final Scanner scanner;

  /** 계정을 골라 로그인하고 메뉴를 보인다. 0이나 입력 끝이면 로그아웃하고 돌아간다. */
  public void run(ClientConfig config) {
    ExchangePrinter printer =
        new ExchangePrinter(new PrintStream(System.out, true, StandardCharsets.UTF_8));
    ConsolePrompt prompt = new ConsolePrompt(scanner, printer);
    Optional<SeedAccount> account = chooseAccount(prompt, printer);
    if (account.isEmpty()) {
      return;
    }
    try (ImapConnection connection =
        ImapConnection.open(config.mailServerHost(), config.imapPort())) {
      if (!login(connection, account.get(), printer)) {
        return;
      }
      MailComposer composer = new MailComposer(config, connection, prompt, printer);
      Pop3InboxScreen pop3InboxScreen = new Pop3InboxScreen(config, prompt, printer);
      ImapMailboxScreen imapMailboxScreen = new ImapMailboxScreen(connection, prompt, printer);
      runMenu(account.get(), prompt, printer, connection, composer, pop3InboxScreen, imapMailboxScreen);
    }
  }

  private Optional<SeedAccount> chooseAccount(ConsolePrompt prompt, ExchangePrinter printer) {
    SeedAccount[] accounts = SeedAccount.values();
    for (int index = 0; index < accounts.length; index++) {
      printer.printNotice(
          String.format(
              Locale.ROOT, MyMailboxConstant.NUMBERED_ITEM_FORMAT, index + 1, accounts[index].getAddress()));
    }
    OptionalInt choice = prompt.readNumber(MyMailboxConstant.ACCOUNT_PROMPT, 0, accounts.length);
    if (choice.isEmpty() || choice.getAsInt() == 0) {
      return Optional.empty();
    }
    return Optional.of(accounts[choice.getAsInt() - 1]);
  }

  /** 인사말을 받고 {@code LOGIN}한다. 서버가 거절하거나 바로 닫으면 false. */
  private boolean login(ImapConnection connection, SeedAccount account, ExchangePrinter printer) {
    String greeting = connection.readGreeting();
    printer.printResponse(greeting);
    printer.endExchange();
    if (ImapResponse.isByeLine(greeting)) {
      return false;
    }
    ImapResponse response =
        ImapConsole.exchange(
            connection, "LOGIN " + account.getAddress() + " " + account.getPassword(), printer);
    if (response.status() != ImapCompletionStatus.OK) {
      printer.printNotice(MyMailboxConstant.LOGIN_FAILED_NOTICE);
      return false;
    }
    return true;
  }

  private void runMenu(
      SeedAccount account,
      ConsolePrompt prompt,
      ExchangePrinter printer,
      ImapConnection connection,
      MailComposer composer,
      Pop3InboxScreen pop3InboxScreen,
      ImapMailboxScreen imapMailboxScreen) {
    while (true) {
      printer.printNotice(String.format(Locale.ROOT, MyMailboxConstant.TITLE_FORMAT, account.getAddress()));
      MyMailboxConstant.MAIN_MENU.forEach(printer::printNotice);
      OptionalInt choice =
          prompt.readNumber(MyMailboxConstant.MENU_PROMPT, 0, MyMailboxConstant.MENU_LARGEST_NUMBER);
      if (choice.isEmpty() || choice.getAsInt() == MyMailboxConstant.MENU_LOGOUT) {
        logout(connection, printer);
        return;
      }
      try {
        boolean serverClosed =
            runChoice(choice.getAsInt(), account, printer, composer, pop3InboxScreen, imapMailboxScreen);
        if (serverClosed) {
          return;
        }
      } catch (MailClientException exception) {
        printer.printNotice(MyMailboxConstant.FAILURE_PREFIX + exception.getMessage());
        if (CONNECTION_LOST_ERRORS.contains(exception.getErrorCode())) {
          return;
        }
      }
    }
  }

  /** 고른 동작을 실행한다. 직접 입력 중 서버가 연결을 닫았으면 true. */
  private boolean runChoice(
      int choice,
      SeedAccount account,
      ExchangePrinter printer,
      MailComposer composer,
      Pop3InboxScreen pop3InboxScreen,
      ImapMailboxScreen imapMailboxScreen) {
    switch (choice) {
      case MyMailboxConstant.MENU_COMPOSE -> composer.compose(account);
      case MyMailboxConstant.MENU_POP3_INBOX -> pop3InboxScreen.run(account);
      case MyMailboxConstant.MENU_MAILBOX_STATUS -> imapMailboxScreen.showMailboxStatus();
      case MyMailboxConstant.MENU_OPEN_MAILBOX -> imapMailboxScreen.openMailbox();
      case MyMailboxConstant.MENU_CHECK_NEW_MAIL -> imapMailboxScreen.checkNewMail();
      case MyMailboxConstant.MENU_FREE_INPUT -> {
        return imapMailboxScreen.freeInput();
      }
      default -> printer.printNotice(MyMailboxConstant.INVALID_MENU_NOTICE);
    }
    return false;
  }

  /** 로그아웃한다. 이미 연결이 끊겼으면 안내만 한다. */
  private void logout(ImapConnection connection, ExchangePrinter printer) {
    try {
      ImapConsole.exchange(connection, "LOGOUT", printer);
    } catch (MailClientException exception) {
      printer.printNotice(MyMailboxConstant.FAILURE_PREFIX + exception.getMessage());
    }
  }
}
