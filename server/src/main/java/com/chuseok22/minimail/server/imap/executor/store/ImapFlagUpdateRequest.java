package com.chuseok22.minimail.server.imap.executor.store;

/**
 * STORE 명령의 플래그 변경 요청 - 바꾸는 방식, 응답 생략 여부, 요청에 포함된 플래그
 * ex) STORE 1 +FLAGS.SILENT (\Seen) -> (ADD, silent = true, seen = true, deleted = false)
 *
 * @author 백지훈
 */
public record ImapFlagUpdateRequest(
  ImapFlagUpdateMode updateMode,
  boolean silent,
  boolean seen,
  boolean deleted
) {

}
