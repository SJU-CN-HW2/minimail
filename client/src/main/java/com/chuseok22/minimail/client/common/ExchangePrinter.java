package com.chuseok22.minimail.client.common;

import java.io.PrintStream;
import lombok.RequiredArgsConstructor;

/**
 * 클라이언트와 서버가 주고받은 줄을 화면에 보여 주는 공용 출력. SMTP·POP3 클라이언트도 이 출력을 쓴다.
 *
 * <pre>
 * C: a1 NOOP
 * S: a1 OK NOOP completed
 * </pre>
 *
 * 보낸 줄은 {@code C: }, 받은 줄은 {@code S: } 로 시작하고, 명령 하나가 끝나면 빈 줄을 하나 넣는다.
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public final class ExchangePrinter {

  private static final String REQUEST_PREFIX = "C: ";
  private static final String RESPONSE_PREFIX = "S: ";

  private final PrintStream output;

  /** 클라이언트가 서버로 보낸 줄을 보여 준다. */
  public void printRequest(String line) {
    printNotice(REQUEST_PREFIX + line);
  }

  /** 서버가 클라이언트로 보낸 줄을 보여 준다. */
  public void printResponse(String line) {
    printNotice(RESPONSE_PREFIX + line);
  }

  /** 명령 하나의 요청과 응답이 끝났음을 빈 줄로 구분한다. */
  public void endExchange() {
    output.println();
    output.flush();
  }

  /** 접두어 없이 안내나 오류 문구를 그대로 보여 준다. */
  public void printNotice(String text) {
    output.println(text);
    output.flush();
  }
}
