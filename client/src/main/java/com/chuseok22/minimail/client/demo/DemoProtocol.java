package com.chuseok22.minimail.client.demo;

import java.util.List;
import java.util.Scanner;

/**
 * 시연할 프로토콜 하나(SMTP, POP3, IMAP)가 {@link DemoRunner}에 내놓는 단계와 연결 제어.
 *
 * @author 백지훈
 */
public interface DemoProtocol {

  /** 제목줄에 쓰는 프로토콜 이름({@code "SMTP"}, {@code "POP3"}, {@code "IMAP"}). */
  String name();

  /** 단계 목록. 한 번 호출로 모두 만들며, 첫 단계가 연결을 연다. */
  List<DemoStep> steps();

  /** 연결이 열려 있는지 알려 준다. 첫 단계 전에는 false다. */
  boolean isOpen();

  /** 직접 입력 모드로 들어간다. 빈 줄 또는 {@link DemoConstant#FREE_INPUT_DONE}이면 돌아온다. */
  void freeInput(Scanner scanner);

  /** {@code q}로 끝낼 때 연결을 정리한다. 이미 닫혀 있으면 무시한다. */
  void closeForQuit();
}
