package com.chuseok22.minimail.server.imap.command;

import java.util.List;

/**
 * 번호 집합의 숫자가 무엇을 가리키는지 Enum
 * ex) FETCH 2:3 -> 메시지 번호 2~3번 메일 / UID FETCH 2:3 -> UID 가 2~3 인 메일
 *
 * @author 백지훈
 */
public enum ImapSequenceSetKind {
  // 메시지 번호 - 메일함을 열었을 때 메일의 순서 (1부터), FETCH · STORE · COPY
  MESSAGE_NUMBER,
  // UID - 메일마다 붙는 고유 번호, UID FETCH · UID STORE · UID COPY
  UID,
  ;

  /**
   * 번호 집합을 이 세션이 보관한 UID 목록 기준의 메시지 번호 목록으로 풀기 - 오름차순, 중복 없음
   * 메시지 번호는 UID 목록의 순서 (1부터)
   */
  public List<Integer> resolve(String sequenceSet, List<Long> uids) {
    return switch (this) {
      case MESSAGE_NUMBER -> ImapSequenceSetResolver.resolve(sequenceSet, uids.size());
      case UID -> ImapSequenceSetResolver.resolveUids(sequenceSet, uids);
    };
  }
}
