package com.chuseok22.minimail.client.mymailbox;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.common.SeedAccount;
import com.chuseok22.minimail.client.config.ClientConfig;
import com.chuseok22.minimail.client.pop3.Pop3Connection;
import java.util.OptionalInt;
import lombok.RequiredArgsConstructor;

/**
 * POP3 받은편지함. 들어올 때 연결해 로그인하고, 메일을 고른 뒤 읽거나 삭제 표시한다. 나갈 때 {@code QUIT}으로 연결을 닫으며 이때
 * 삭제 표시한 메일이 실제로 지워진다. POP3 실패는 여기서 안내하고 끝내므로 IMAP 연결에는 영향이 없다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class Pop3InboxScreen {

  private static final String STAT_SEPARATOR = " ";
  private static final int STAT_COUNT_INDEX = 1;

  private final ClientConfig config;
  private final ConsolePrompt prompt;
  private final ExchangePrinter printer;

  /** 받은편지함에 들어가 메일을 고르고 다룬다. 0을 고르거나 입력이 끝나면 {@code QUIT} 후 돌아간다. */
  public void run(SeedAccount account) {
    try (Pop3Connection connection = new Pop3Connection(config.mailServerHost(), config.pop3Port())) {
      connection.expectOk();
      connection.command("USER " + account.getAddress());
      connection.command("PASS " + account.getPassword());
      browse(connection);
      connection.command("QUIT");
    } catch (MailClientException exception) {
      printer.printNotice(MyMailboxConstant.FAILURE_PREFIX + exception.getMessage());
    }
    printer.endExchange();
  }

  /** {@code STAT} 응답({@code +OK 개수 크기})의 메일 개수. */
  static int messageCount(String statReply) {
    String[] tokens = statReply.split(STAT_SEPARATOR);
    try {
      return Integer.parseInt(tokens[STAT_COUNT_INDEX]);
    } catch (NumberFormatException | ArrayIndexOutOfBoundsException exception) {
      throw new MailClientException(ClientErrorCode.POP3_ERROR_REPLY, statReply);
    }
  }

  /**
   * 메일 번호를 고르게 한다. 번호의 최댓값은 로그인 때의 메일 개수다(POP3는 세션 동안 번호가 바뀌지 않는다). 삭제 표시한 번호를
   * 다시 고르면 서버의 {@code -ERR}을 보여 준다.
   */
  private void browse(Pop3Connection connection) {
    int largestNumber = messageCount(connection.command("STAT"));
    connection.multiLineCommand("LIST");
    if (largestNumber == 0) {
      printer.printNotice(MyMailboxConstant.NO_MAIL_NOTICE);
      return;
    }
    while (true) {
      OptionalInt mailNumber = prompt.readNumber(MyMailboxConstant.MAIL_PROMPT, 0, largestNumber);
      if (mailNumber.isEmpty() || mailNumber.getAsInt() == MyMailboxConstant.MAIL_BACK) {
        return;
      }
      if (!handleMail(connection, mailNumber.getAsInt())) {
        return;
      }
    }
  }

  /** 고른 메일의 동작 메뉴. 입력이 끝나면 false, 그 밖에는 true(번호 고르기로 돌아감)를 돌려준다. */
  private boolean handleMail(Pop3Connection connection, int mailNumber) {
    while (true) {
      printer.printNotice(MyMailboxConstant.POP3_MAIL_MENU);
      OptionalInt action =
          prompt.readNumber(MyMailboxConstant.ACTION_PROMPT, 0, MyMailboxConstant.POP3_MAIL_DELETE);
      if (action.isEmpty()) {
        return false;
      }
      switch (action.getAsInt()) {
        case MyMailboxConstant.MAIL_READ -> runShowingRejection(() -> connection.multiLineCommand("RETR " + mailNumber));
        case MyMailboxConstant.POP3_MAIL_DELETE -> {
          if (runShowingRejection(() -> connection.command("DELE " + mailNumber))) {
            printer.printNotice(MyMailboxConstant.DELETE_ON_QUIT_NOTICE);
            connection.multiLineCommand("LIST");
            return true;
          }
        }
        case MyMailboxConstant.MAIL_BACK -> {
          return true;
        }
        default -> printer.printNotice(MyMailboxConstant.INVALID_MENU_NOTICE);
      }
    }
  }

  /** 명령을 실행하고, 서버가 {@code -ERR}로 거절하면 안내만 하고 false를 돌려준다. 연결 오류는 그대로 던진다. */
  private boolean runShowingRejection(Runnable command) {
    try {
      command.run();
      return true;
    } catch (MailClientException exception) {
      if (exception.getErrorCode() != ClientErrorCode.POP3_ERROR_REPLY) {
        throw exception;
      }
      printer.printNotice(MyMailboxConstant.FAILURE_PREFIX + exception.getMessage());
      return false;
    }
  }
}
