package com.chuseok22.minimail.server.imap.command;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

/**
 * 메시지 번호 집합 해석 (RFC 3501 sequence-set)
 * - 번호는 1부터, * 는 가장 큰 번호 (메시지 수)
 * - 번호끼리는 , 로 이어쓰고 범위는 : 로 씀 (순서 상관없음 ex. 4:2 == 2:4)
 * ex) 메시지 5개 인 경우
 * Client "1,3:4" -> Server [1, 3, 4]
 * Client "*" -> Server [5]
 * Client "4:2" -> Server [2, 3, 4]
 *
 * @author 백지훈
 */
@UtilityClass
@Slf4j
public class ImapSequenceSetResolver {

  // 번호 한 개 - 숫자 1~9자리 (int 범위 안에서 파싱하기 위한 제한)
  private final Pattern NUMBER_PATTERN = Pattern.compile("[0-9]{1,9}");

  // UID 한 개 - 숫자 1~10자리 (UID 는 32비트 양수까지 쓰므로 long 으로 파싱)
  private final Pattern UID_PATTERN = Pattern.compile("[0-9]{1,10}");

  /**
   * 번호 집합을 메시지 번호 목록으로 풀기 - 오름차순, 중복 없음
   * 문법이 틀리거나 번호가 1 ~ 메시지 수를 벗어나면 BAD 응답 (메시지가 하나도 없는 메일함은 항상 BAD)
   * 클라이언트가 보낸 메일 번호 표기 문자열 1:3,5, * 을 서버가 쓰는 메시지 번호 목록 [1, 2, 3, 5] 으로 변환
   */
  public List<Integer> resolve(String sequenceSet, int messageCount) {
    Set<Integer> messageNumbers = new TreeSet<>();
    for (String part : sequenceSet.split(",", -1)) {
      String[] bounds = part.split(":", -1);
      if (bounds.length > 2) {
        throw invalid(sequenceSet);
      }
      int first = toMessageNumber(bounds[0], messageCount, sequenceSet);
      int last = bounds.length == 2 ? toMessageNumber(bounds[1], messageCount, sequenceSet) : first;
      for (int number = Math.min(first, last); number <= Math.max(first, last); number++) {
        messageNumbers.add(number);
      }
    }
    return List.copyOf(messageNumbers);
  }

  /**
   * 번호 한 개 해석 - * 는 메시지 수, 1 ~ 메시지 수를 벗어나면 BAD 응답
   */
  private int toMessageNumber(String token, int messageCount, String sequenceSet) {
    int number;
    if ("*".equals(token)) {
      number = messageCount;
    } else if (NUMBER_PATTERN.matcher(token).matches()) {
      number = Integer.parseInt(token);
    } else {
      throw invalid(sequenceSet);
    }
    if (number < 1 || number > messageCount) {
      throw invalid(sequenceSet);
    }
    return number;
  }

  /**
   * UID 집합을 메시지 번호 목록으로 풀기 - 오름차순, 중복 없음
   * 번호 집합과 달리 숫자가 메시지 번호가 아니라 UID 이고, * 는 가장 큰 UID
   * 메일함에 없는 UID 는 오류 없이 무시 (메일함이 비어 있어도 오류가 아님), 문법이 틀리거나 0 이면 BAD 응답
   * ex) UID 가 [10, 11, 12, 14] 일 때 "11:12" -> [2, 3] / "13" -> [] / "100:*" -> [4] (가장 큰 UID 는 항상 포함)
   */
  public List<Integer> resolveUids(String uidSet, List<Long> uids) {
    long largestUid = uids.isEmpty() ? 0 : uids.getLast();
    Set<Integer> messageNumbers = new TreeSet<>();
    for (String part : uidSet.split(",", -1)) {
      String[] bounds = part.split(":", -1);
      if (bounds.length > 2) {
        throw invalid(uidSet);
      }
      long first = toUid(bounds[0], largestUid, uidSet);
      long last = bounds.length == 2 ? toUid(bounds[1], largestUid, uidSet) : first;
      long lowestUid = Math.min(first, last);
      long highestUid = Math.max(first, last);
      for (int index = 0; index < uids.size(); index++) {
        long uid = uids.get(index);
        if (uid >= lowestUid && uid <= highestUid) {
          messageNumbers.add(index + 1);
        }
      }
    }
    return List.copyOf(messageNumbers);
  }

  /**
   * UID 한 개 해석 - * 는 가장 큰 UID, 0 이거나 숫자가 아니면 BAD 응답 (메일함에 있는지는 확인하지 않음)
   */
  private long toUid(String token, long largestUid, String uidSet) {
    if ("*".equals(token)) {
      return largestUid;
    }
    if (!UID_PATTERN.matcher(token).matches()) {
      throw invalid(uidSet);
    }
    long uid = Long.parseLong(token);
    if (uid < 1) {
      throw invalid(uidSet);
    }
    return uid;
  }

  private MailServerException invalid(String sequenceSet) {
    log.warn("[IMAP]: 메시지 번호 집합이 올바르지 않습니다 - 번호 집합: {}", sequenceSet);
    return new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
  }
}
