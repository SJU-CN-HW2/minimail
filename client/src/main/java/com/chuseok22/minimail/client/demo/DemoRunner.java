package com.chuseok22.minimail.client.demo;

import com.chuseok22.minimail.client.common.ClientErrorCode;
import com.chuseok22.minimail.client.common.ExchangePrinter;
import com.chuseok22.minimail.client.common.MailClientException;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import lombok.RequiredArgsConstructor;

/**
 * 프로토콜 목록의 단계를 Enter로 한 단계씩 실행하는 시연 실행기.
 *
 * <p>단계마다 제목줄을 보이고 입력을 받는다. Enter는 단계 실행, {@code i}는 직접 입력, {@code q}는 종료다.
 * 입력 스트림이 끝나면 {@code q}로 취급한다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class DemoRunner {

  private final Scanner scanner;
  private final ExchangePrinter printer;

  /** 주어진 순서대로 프로토콜을 실행한다. 사용자가 {@code q}를 입력하면 그 자리에서 끝낸다. */
  public void runAll(List<DemoProtocol> protocols) {
    List<List<DemoStep>> stepsPerProtocol = protocols.stream().map(DemoProtocol::steps).toList();
    int totalStepCount = stepsPerProtocol.stream().mapToInt(List::size).sum();
    int finishedStepCount = 0;
    for (int index = 0; index < protocols.size(); index++) {
      List<DemoStep> steps = stepsPerProtocol.get(index);
      boolean quit = runProtocol(protocols.get(index), steps, finishedStepCount, totalStepCount);
      if (quit) {
        return;
      }
      finishedStepCount += steps.size();
    }
  }

  /** 프로토콜 하나의 단계를 차례로 실행한다. 사용자가 종료를 골랐으면 true를 돌려준다. */
  private boolean runProtocol(
      DemoProtocol protocol, List<DemoStep> steps, int finishedStepCount, int totalStepCount) {
    for (int index = 0; index < steps.size(); index++) {
      if (index > 0 && !protocol.isOpen()) {
        printer.printNotice(DemoConstant.SKIP_NOTICE);
        return false;
      }
      DemoStep step = steps.get(index);
      printStepHeader(protocol, step, finishedStepCount + index + 1, totalStepCount);
      if (runStep(protocol, step)) {
        return true;
      }
    }
    return false;
  }

  private void printStepHeader(
      DemoProtocol protocol, DemoStep step, int stepNumber, int totalStepCount) {
    printer.printNotice(
        String.format(
            Locale.ROOT,
            DemoConstant.STEP_HEADER_FORMAT,
            stepNumber,
            totalStepCount,
            protocol.name(),
            step.command(),
            step.description(),
            step.stateChange()));
    printer.printNotice(DemoConstant.INPUT_HINT);
  }

  /**
   * 단계 하나의 입력을 받아 처리한다. 종료를 골랐으면 true, 아니면 false를 돌려준다. 직접 입력 중 연결이 닫히면 단계를
   * 실행하지 않고 false를 돌려주며, 남은 단계는 {@link #runProtocol}의 건너뛰기 검사가 처리한다.
   */
  private boolean runStep(DemoProtocol protocol, DemoStep step) {
    while (true) {
      String input = readInput();
      if (input.equals(DemoConstant.INPUT_RUN)) {
        runGuarded(step.action());
        return false;
      }
      if (input.equals(DemoConstant.INPUT_FREE)) {
        if (runFreeInput(protocol)) {
          return false;
        }
      } else if (input.equals(DemoConstant.INPUT_QUIT)) {
        runGuarded(() -> closeIfOpen(protocol));
        return true;
      } else {
        printer.printNotice(DemoConstant.INVALID_INPUT_NOTICE);
      }
    }
  }

  /** 한 줄을 읽어 앞뒤 공백을 지운다. 입력이 끝났으면 종료어를 돌려준다. */
  private String readInput() {
    if (!scanner.hasNextLine()) {
      return DemoConstant.INPUT_QUIT;
    }
    return scanner.nextLine().strip();
  }

  /**
   * 연결이 열려 있을 때만 직접 입력 모드로 들어가고, 아니면 접속 단계를 먼저 실행하라고 안내한다. 직접 입력 중 연결이
   * 닫혔으면 true를 돌려준다. 접속 전 거절은 연결이 닫혀 있어도 false다.
   */
  private boolean runFreeInput(DemoProtocol protocol) {
    if (!protocol.isOpen()) {
      printer.printNotice(DemoConstant.OPEN_FIRST_NOTICE);
      return false;
    }
    printer.printNotice(DemoConstant.FREE_INPUT_HINT);
    runGuarded(() -> protocol.freeInput(scanner));
    return !protocol.isOpen();
  }

  private void closeIfOpen(DemoProtocol protocol) {
    if (protocol.isOpen()) {
      protocol.closeForQuit();
    }
  }

  /** 동작을 실행하고, 실패하면 {@code 실패: 메시지}로 보이고 시연은 계속한다. */
  private void runGuarded(Runnable action) {
    try {
      action.run();
    } catch (MailClientException exception) {
      printFailure(exception.getMessage());
    } catch (RuntimeException exception) {
      printFailure(new MailClientException(ClientErrorCode.UNEXPECTED_ERROR).getMessage());
    }
  }

  private void printFailure(String message) {
    printer.printNotice(DemoConstant.FAILURE_PREFIX + message);
  }
}
