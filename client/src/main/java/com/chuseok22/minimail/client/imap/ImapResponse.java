package com.chuseok22.minimail.client.imap;

import java.util.List;

/**
 * 명령 하나에 대한 서버 응답 전체.
 *
 * @param tag 클라이언트가 붙인 태그
 * @param lines 서버가 보낸 줄을 보낸 순서 그대로. 태그 없는 응답({@code * ...})과 마지막 태그 완료 줄을 포함한다
 * @param status 태그 완료 줄의 결과
 *
 * @author 백지훈
 */
public record ImapResponse(String tag, List<String> lines, ImapCompletionStatus status) {

  private static final String BYE_PREFIX = "* BYE";

  public ImapResponse {
    lines = List.copyOf(lines);
  }

  /** 응답에 서버가 곧 연결을 닫겠다는 {@code * BYE} 줄이 있는지 확인한다. */
  public boolean serverClosing() {
    return lines.stream().anyMatch(ImapResponse::isByeLine);
  }

  /** 줄이 {@code * BYE} 로 시작하는지 대소문자 구분 없이 확인한다. */
  public static boolean isByeLine(String line) {
    return line.regionMatches(true, 0, BYE_PREFIX, 0, BYE_PREFIX.length());
  }
}
