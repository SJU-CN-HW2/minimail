package com.chuseok22.minimail.client.mymailbox;

import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.imap.ImapCompletionStatus;
import com.chuseok22.minimail.client.imap.ImapConnection;
import com.chuseok22.minimail.client.imap.ImapConsole;
import com.chuseok22.minimail.client.imap.ImapResponse;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import lombok.RequiredArgsConstructor;

/**
 * 내 메일함의 IMAP 화면. 로그인한 IMAP 연결 하나로 메일함 목록·상태를 보이고, 메일함을 열어 메일을 고른 뒤 읽기·읽음 표시·휴지통
 * 이동·삭제를 한다. 모든 명령은 {@link ImapConsole#exchange}로 보내 요청·응답 원문을 화면에 보인다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class ImapMailboxScreen {

  private final ImapConnection connection;
  private final ConsolePrompt prompt;
  private final ExchangePrinter printer;

  /** 메일함 목록과 메일함마다 메일 수·안 읽은 메일 수를 보인다. */
  public void showMailboxStatus() {
    for (String mailboxName : listMailboxes()) {
      exchange("STATUS " + ImapResponseReader.quoted(mailboxName) + MyMailboxConstant.STATUS_ITEMS);
    }
  }

  /** 메일함을 골라 열고 헤더 목록에서 메일을 고르게 한다. */
  public void openMailbox() {
    List<String> mailboxNames = listMailboxes();
    printNumbered(mailboxNames);
    OptionalInt choice = prompt.readNumber(MyMailboxConstant.MAILBOX_PROMPT, 0, mailboxNames.size());
    if (choice.isEmpty() || choice.getAsInt() == MyMailboxConstant.MAIL_BACK) {
      return;
    }
    browse(mailboxNames.get(choice.getAsInt() - 1));
  }

  /** 열린 메일함에 새 메일이 왔는지 {@code NOOP}으로 확인한다. */
  public void checkNewMail() {
    exchange("NOOP");
  }

  /** 열린 IMAP 연결에 명령을 직접 보낸다. 빈 줄이면 돌아간다. 서버가 연결을 닫으면 true를 돌려준다. */
  public boolean freeInput() {
    printer.printNotice(MyMailboxConstant.FREE_INPUT_NOTICE);
    while (true) {
      Optional<String> commandText = prompt.readLine(MyMailboxConstant.FREE_INPUT_PROMPT);
      if (commandText.isEmpty() || commandText.get().isEmpty()) {
        return false;
      }
      if (exchange(commandText.get()).serverClosing()) {
        return true;
      }
    }
  }

  private List<String> listMailboxes() {
    return ImapResponseReader.mailboxNames(exchange(MyMailboxConstant.LIST_ALL_MAILBOXES));
  }

  /** 메일함을 열고(SELECT) 헤더 목록을 보인 뒤 메일을 고르게 한다. 메일 동작에서 돌아오면 다시 열어 목록을 새로 보인다. */
  private void browse(String mailboxName) {
    while (true) {
      ImapResponse selected = exchange("SELECT " + ImapResponseReader.quoted(mailboxName));
      if (selected.status() != ImapCompletionStatus.OK) {
        return;
      }
      int mailCount = ImapResponseReader.existsCount(selected);
      if (mailCount == 0) {
        printer.printNotice(MyMailboxConstant.NO_MAIL_NOTICE);
        return;
      }
      exchange(MyMailboxConstant.HEADER_LIST_COMMAND);
      OptionalInt mailNumber = prompt.readNumber(MyMailboxConstant.MAIL_PROMPT, 0, mailCount);
      if (mailNumber.isEmpty() || mailNumber.getAsInt() == MyMailboxConstant.MAIL_BACK) {
        return;
      }
      if (!handleMail(mailboxName, mailNumber.getAsInt())) {
        return;
      }
    }
  }

  /**
   * 고른 메일의 동작 메뉴. 뒤로를 고르거나 삭제·이동을 마쳤으면 true(목록을 새로 보임), 입력이 끝나면 false를 돌려준다. Trash에서는
   * 휴지통 이동을 보이지도 받지도 않는다.
   */
  private boolean handleMail(String mailboxName, int mailNumber) {
    boolean inTrash = MyMailboxConstant.TRASH_MAILBOX.equalsIgnoreCase(mailboxName);
    while (true) {
      printer.printNotice(inTrash ? MyMailboxConstant.IMAP_TRASH_MAIL_MENU : MyMailboxConstant.IMAP_MAIL_MENU);
      OptionalInt action =
          prompt.readNumber(MyMailboxConstant.ACTION_PROMPT, 0, MyMailboxConstant.IMAP_MAIL_DELETE);
      if (action.isEmpty()) {
        return false;
      }
      switch (action.getAsInt()) {
        case MyMailboxConstant.MAIL_BACK -> {
          return true;
        }
        case MyMailboxConstant.MAIL_READ -> exchange("FETCH " + mailNumber + " BODY[]");
        case MyMailboxConstant.IMAP_MAIL_MARK_SEEN -> exchange("STORE " + mailNumber + " +FLAGS (\\Seen)");
        case MyMailboxConstant.IMAP_MAIL_MOVE_TO_TRASH -> {
          if (inTrash) {
            printer.printNotice(MyMailboxConstant.INVALID_MENU_NOTICE);
          } else if (runAll(
              "COPY " + mailNumber + " " + ImapResponseReader.quoted(MyMailboxConstant.TRASH_MAILBOX),
              "STORE " + mailNumber + " +FLAGS (\\Deleted)",
              "EXPUNGE")) {
            return true;
          }
        }
        case MyMailboxConstant.IMAP_MAIL_DELETE -> {
          if (runAll("STORE " + mailNumber + " +FLAGS (\\Deleted)", "EXPUNGE")) {
            return true;
          }
        }
        default -> printer.printNotice(MyMailboxConstant.INVALID_MENU_NOTICE);
      }
    }
  }

  /** 명령을 차례로 보낸다. 하나라도 OK가 아니면 남은 명령은 보내지 않고 false를 돌려준다. */
  private boolean runAll(String... commandTexts) {
    for (String commandText : commandTexts) {
      if (exchange(commandText).status() != ImapCompletionStatus.OK) {
        return false;
      }
    }
    return true;
  }

  private void printNumbered(List<String> names) {
    for (int index = 0; index < names.size(); index++) {
      printer.printNotice(
          String.format(Locale.ROOT, MyMailboxConstant.NUMBERED_ITEM_FORMAT, index + 1, names.get(index)));
    }
  }

  private ImapResponse exchange(String commandText) {
    return ImapConsole.exchange(connection, commandText, printer);
  }
}
