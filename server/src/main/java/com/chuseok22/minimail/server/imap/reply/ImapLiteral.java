package com.chuseok22.minimail.server.imap.reply;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * 응답에 literal({n}) 로 실어 보내는 값 하나 ex) BODY[] {123} + 원문
 * - 본문은 Session.writeLine 으로 줄마다 보내므로 내용은 비었거나 CRLF 로 끝나야 함
 * - 그래야 줄마다 보낸 바이트 합이 {n} 과 같음 - 아니면 응답을 쓰기 전에 예외
 *
 * @author 백지훈
 */
public record ImapLiteral(
  String name,
  byte[] content
) {

  private static final String LINE_TERMINATOR = "\r\n";

  public ImapLiteral {
    content = content.clone();
    String text = new String(content, StandardCharsets.UTF_8);
    if (!text.isEmpty() && !text.endsWith(LINE_TERMINATOR)) {
      throw new IllegalStateException("literal 내용이 CRLF 로 끝나지 않습니다: " + name);
    }
  }

  @Override
  public byte[] content() {
    return content.clone();
  }

  /**
   * 줄 끝(CRLF)을 뺀 줄 목록 - 끝의 빈 줄도 보존 (split 의 -1), 마지막 빈 원소만 뺌
   * ex) "a\r\n\r\n" -> [a, ""] / "" -> []
   */
  public List<String> lines() {
    String text = new String(content, StandardCharsets.UTF_8);
    if (text.isEmpty()) {
      return List.of();
    }
    String[] parts = text.split(LINE_TERMINATOR, -1);
    return List.copyOf(Arrays.asList(parts).subList(0, parts.length - 1));
  }
}
