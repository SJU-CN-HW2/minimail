package com.chuseok22.minimail.server.imap.command;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.common.util.StringUtils;
import com.chuseok22.minimail.server.imap.ImapConstant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;

/**
 * @author 백지훈
 */
@Slf4j
public final class ImapCommandParser {

  private static final Pattern TAG_PATTERN = Pattern.compile("[ \\t]*([A-Za-z0-9._-]+)(?=[ \\t()]|$)");
  // 줄 끝에서 뒤따르는 본문 바이트 수를 알리는 literal ex) {123}
  private static final Pattern LITERAL_PATTERN = Pattern.compile("\\{\\d+}");

  /**
   * IMAP 클라이언트 명령을 분리
   * Tag / Command / Arguments
   * ex) A001 FETCH 1 (UID FLAGS RFC822.SIZE)
   * Tag - A001
   * Command - FETCH
   * Arguments - 1, (, UID, FLAGS, RFC822.SIZE, )
   */
  public ImapCommand parse(String line) {
    if (StringUtils.isNullOrBlank(line)) {
      log.error("[IMAP]: 명령어가 비어있습니다");
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }

    // Tag 추출
    String tag = extractTag(line);
    if (ImapConstant.IMAP_UNTAGGED.equals(tag)) {
      log.error("[IMAP]: Tag가 올바르지 않습니다");
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }

    // 명령어 토큰화
    List<String> tokens = tokenize(line);
    if (tokens.size() < 2) {
      log.error("IMAP 명령어는 최소한 Tag와 Command를 포함해야합니다: {}", line);
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }

    // Command 추출
    ImapCommandType commandType = ImapCommandType.from(tokens.get(1));

    // 마지막 인자가 literal({n}) 이면 뒤에 본문 바이트가 따라옴 - APPEND 만 허용
    if (commandType != ImapCommandType.APPEND && LITERAL_PATTERN.matcher(tokens.getLast()).matches()) {
      log.warn("[IMAP]: literal 은 APPEND 에서만 쓸 수 있습니다 - 명령어: {}", line);
      throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
    }

    return new ImapCommand(
      tag,
      commandType,
      List.copyOf(tokens.subList(2, tokens.size()))
    );
  }

  /**
   * 명령어를 토큰으로 분리
   * A001 FETCH 1 (UID FLAGS RFC822.SIZE)
   * A001 / FETCH / 1 / ( / UID / FLAGS / RFC822.SIZE / ) 분리
   */
  public List<String> tokenize(String command) {
    List<String> tokens = new ArrayList<>();
    int index = 0;

    while (index < command.length()) {
      // 현재 위치의 문자 탐색
      char currentCharacter = command.charAt(index);

      // 현재 문자가 공백이거나 \t 인 경우
      if (currentCharacter == ' ' || currentCharacter == '\t') {
        index++;
        continue;
      }

      // 소괄호는 토큰에 추가
      if (currentCharacter == '(' || currentCharacter == ')') {
        tokens.add(String.valueOf(currentCharacter));
        index++;
        continue;
      }

      // 큰따옴표 시작 시 - 큰따옴표 내부에 있는 토큰 추출
      if (currentCharacter == '"') {
        StringBuilder stringBuilder = new StringBuilder();
        index++;
        boolean closed = false;

        while (index < command.length()) {
          char quotedCharacter = command.charAt(index++);

          // 큰따옴표 닫힌경우
          if (quotedCharacter == '"') {
            closed = true;
            break;
          }

          // 역슬래시 처리 - \" 와 같은 실제 문자 검증
          if (quotedCharacter == '\\') {
            // 오류 - 역슬래시가 명령에 마지막인 경우
            if (index >= command.length()) {
              log.error("IMAP 명령어 마지막이 역슬래시로 종료됩니다 - 명령어: {}", command);
              throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
            }

            char escapedCharacter = command.charAt(index++);
            if (escapedCharacter != '"' && escapedCharacter != '\\') {
              log.error("IMAP 명령어 내부 잘못된 역슬래시 사용 - 명령어: {}", command);
              throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
            }
            stringBuilder.append(escapedCharacter);
          } else { // 역슬래시 & 큰따옴표가 아닌경우
            // 잘못된 문자
            if (quotedCharacter == '\r' || quotedCharacter == '\n' || quotedCharacter == '\0') {
              log.error("IMAP 명령어 내부 허용되지 않는 문자 - 명령어: {}, 오류 문자: {}", command, quotedCharacter);
              throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
            }
            stringBuilder.append(quotedCharacter);
          }
        }

        // 큰따옴표가 정상적으로 닫히지 않은 경우
        if (!closed) {
          log.error("IMAP 명령어 큰따옴표 미종료 - 명령어: {}", command);
          throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
        }

        // 큰따옴표 종료 후 구분자 검증 (ex. "username"abc 는 잘못됨)
        if (index < command.length()) {
          char characterAfterQuote = command.charAt(index);

          if (characterAfterQuote != ' ' && characterAfterQuote != '\t' && characterAfterQuote != '(' && characterAfterQuote != ')') {
            log.error("IMAP 명령어 큰따옴표 종료 후 구분자 오류 - 명령어: {}", command);
            throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
          }
        }

        tokens.add(stringBuilder.toString());
        continue;
      }

      // 일반 문자열 추출
      int startIndex = index;

      while (index < command.length()) {
        char tokenCharacter = command.charAt(index);

        // 공백 or 소괄호 만나면 현재 토큰 종료
        if (tokenCharacter == ' ' || tokenCharacter == '(' || tokenCharacter == ')' || tokenCharacter == '\t') {
          break;
        }

        // 대괄호는 짝 ] 까지 (안의 공백·괄호 포함) 같은 토큰 ex) BODY.PEEK[HEADER.FIELDS (FROM SUBJECT)]
        if (tokenCharacter == '[') {
          index = findClosingBracket(command, index) + 1;
          continue;
        }

        // 일반 문자열 내부에서 허용되지 않는 문자 - 오류
        if (tokenCharacter == '"' || tokenCharacter == '\r' || tokenCharacter == '\n' || tokenCharacter == '\0') {
          log.error("IMAP 명령어 일반 문자열 내부 허용되지 않는 문자 - 문자열: {}, 오류 문자: {}", command, tokenCharacter);
          throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
        }
        index++;
      }

      // {startIndex ~ index - 1} 하나의 토큰으로 추출
      String stringToken = command.substring(startIndex, index);
      tokens.add(stringToken);
    }

    return tokens;
  }

  /**
   * 여는 대괄호 위치부터 짝이 되는 ] 위치 찾기 (중첩 없음)
   * ] 가 없거나 안에 줄바꿈·NUL 이 있으면 BAD
   */
  private int findClosingBracket(String command, int openIndex) {
    for (int index = openIndex + 1; index < command.length(); index++) {
      char bracketCharacter = command.charAt(index);
      if (bracketCharacter == ']') {
        return index;
      }
      if (bracketCharacter == '\r' || bracketCharacter == '\n' || bracketCharacter == '\0') {
        break;
      }
    }
    log.error("IMAP 명령어 대괄호 미종료 - 명령어: {}", command);
    throw new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
  }

  /**
   * 줄 맨 앞의 Tag 추출
   * 올바른 Tag 가 없으면 * 응답
   * ex) "A001 NOOP" -> A001 / "A@1 NOOP" -> *
   */
  public String extractTag(String line) {
    if (StringUtils.isNullOrBlank(line)) {
      return ImapConstant.IMAP_UNTAGGED;
    }
    Matcher matcher = TAG_PATTERN.matcher(line);
    if (matcher.lookingAt()) {
      return matcher.group(1);
    }
    return ImapConstant.IMAP_UNTAGGED;
  }
}
