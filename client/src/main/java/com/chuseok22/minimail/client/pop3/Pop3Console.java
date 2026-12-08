package com.chuseok22.minimail.client.pop3;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.MailClientException;
import com.chuseok22.minimail.client.config.ClientConfig;
import java.util.Scanner;
import lombok.RequiredArgsConstructor;

/**
 * 콘솔에서 입력받아 POP3로 메일함 확인
 * 접속 -> USER -> PASS -> (LIST, RETR, DELE, RSET 반복) -> QUIT
 *
 * @author 이고은
 */
@RequiredArgsConstructor
public class Pop3Console {

  private static final String MENU_LIST = "1";
  private static final String MENU_RETRIEVE = "2";
  private static final String MENU_DELETE = "3";
  private static final String MENU_RESET = "4";
  private static final String MENU_QUIT = "0";

  private final Scanner scanner;

  public void run(ClientConfig config) {
    String address = read("메일 주소");
    String password = read("비밀번호");
    try (Pop3Connection connection = new Pop3Connection(config.mailServerHost(), config.pop3Port())) {
      connection.expectOk();
      connection.command("USER " + address);
      connection.command("PASS " + password);
      while (true) {
        printMenu();
        String choice = scanner.nextLine().strip();
        if (choice.equals(MENU_QUIT)) {
          connection.command("QUIT");
          return;
        }
        runMenu(connection, choice);
      }
    }
  }

  private void printMenu() {
    System.out.println();
    System.out.println(MENU_LIST + ". 메일 목록 (LIST)");
    System.out.println(MENU_RETRIEVE + ". 메일 읽기 (RETR)");
    System.out.println(MENU_DELETE + ". 삭제 표시 (DELE)");
    System.out.println(MENU_RESET + ". 삭제 표시 취소 (RSET)");
    System.out.println(MENU_QUIT + ". 끝내기 (QUIT, 삭제 표시한 메일 삭제)");
    System.out.print("선택: ");
  }

  /**
   * 메뉴 하나 실행, 서버가 -ERR로 답해도 세션은 이어감
   */
  private void runMenu(Pop3Connection connection, String choice) {
    try {
      switch (choice) {
        case MENU_LIST -> connection.multiLineCommand("LIST");
        case MENU_RETRIEVE -> connection.multiLineCommand("RETR " + read("메일 번호"));
        case MENU_DELETE -> connection.command("DELE " + read("메일 번호"));
        case MENU_RESET -> connection.command("RSET");
        default -> System.out.println("없는 메뉴입니다.");
      }
    } catch (MailClientException exception) {
      if (exception.getErrorCode() != ClientErrorCode.POP3_ERROR_REPLY) {
        throw exception;
      }
      System.out.println("실패: " + exception.getMessage());
    }
  }

  private String read(String name) {
    System.out.print(name + ": ");
    return scanner.nextLine().strip();
  }
}
