package com.chuseok22.minimail.server.imap.executor.fetch;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

/**
 * FETCH 로 요청한 본문 섹션 하나 (RFC 3501 6.4.5)
 * - 지원: BODY[] / BODY[HEADER] / BODY[TEXT] / BODY[HEADER.FIELDS (이름 ...)] 와 각각의 BODY.PEEK[...]
 * - PEEK 가 아니면 읽을 때 \Seen 이 켜짐 (켜는 일은 FETCH 실행기가 함)
 * - 지원하지 않는 섹션·부분 가져오기(<0.10>)는 NO, 형식 오류는 BAD
 * ex) BODY.PEEK[HEADER.FIELDS (FROM SUBJECT)] -> (HEADER_FIELDS, [FROM, SUBJECT], peek = true)
 *
 * @author 백지훈
 */
@Slf4j
public record ImapBodySection(ImapBodySectionKind kind, List<String> fieldNames, boolean peek) {

  private static final String BODY_PREFIX = "BODY[";
  private static final String BODY_PEEK_PREFIX = "BODY.PEEK[";
  private static final String SECTION_END = "]";
  private static final String SECTION_HEADER = "HEADER";
  private static final String SECTION_TEXT = "TEXT";
  private static final String SECTION_HEADER_FIELDS = "HEADER.FIELDS ";
  private static final String LINE_TERMINATOR = "\r\n";
  private static final byte[] HEADER_END = "\r\n\r\n".getBytes(StandardCharsets.US_ASCII);

  public ImapBodySection {
    fieldNames = List.copyOf(fieldNames);
  }

  /**
   * FETCH 항목 토큰을 본문 섹션으로 해석 - BODY[ 나 BODY.PEEK[ 로 시작하지 않으면 empty
   */
  public static Optional<ImapBodySection> parse(String token) {
    String normalizedToken = token.toUpperCase(Locale.ROOT);
    boolean peek;
    String rest;
    if (normalizedToken.startsWith(BODY_PEEK_PREFIX)) {
      peek = true;
      rest = normalizedToken.substring(BODY_PEEK_PREFIX.length());
    } else if (normalizedToken.startsWith(BODY_PREFIX)) {
      peek = false;
      rest = normalizedToken.substring(BODY_PREFIX.length());
    } else {
      return Optional.empty();
    }

    // ] 뒤에 무언가 있으면 부분 가져오기(<0.10>) 등 - 지원하지 않음
    if (!rest.endsWith(SECTION_END) || rest.indexOf(SECTION_END) != rest.length() - 1) {
      throw unsupported(token);
    }
    String section = rest.substring(0, rest.length() - 1);
    return Optional.of(parseSection(section, peek, token));
  }

  /**
   * 응답에 쓰는 항목 이름 - .PEEK 는 빼고 필드 이름은 대문자 (RFC 3501 7.4.2)
   */
  public String responseName() {
    return switch (kind) {
      case FULL -> BODY_PREFIX + SECTION_END;
      case HEADER -> BODY_PREFIX + SECTION_HEADER + SECTION_END;
      case TEXT -> BODY_PREFIX + SECTION_TEXT + SECTION_END;
      case HEADER_FIELDS ->
        BODY_PREFIX + SECTION_HEADER_FIELDS + "(" + String.join(" ", fieldNames) + ")" + SECTION_END;
    };
  }

  /**
   * 원문에서 이 섹션의 바이트를 잘라냄
   * - 헤더는 첫 빈 줄까지 (빈 줄 포함), 본문은 그 뒤
   * - 빈 줄이 없으면 헤더 = 원문 전체, 본문 = 빈 배열
   */
  public byte[] extract(byte[] rawMessage) {
    int headerLength = headerLength(rawMessage);
    return switch (kind) {
      case FULL -> rawMessage.clone();
      case HEADER -> Arrays.copyOfRange(rawMessage, 0, headerLength);
      case TEXT -> Arrays.copyOfRange(rawMessage, headerLength, rawMessage.length);
      case HEADER_FIELDS -> matchingHeaderFields(Arrays.copyOfRange(rawMessage, 0, headerLength));
    };
  }

  private static ImapBodySection parseSection(String section, boolean peek, String token) {
    if (section.isEmpty()) {
      return new ImapBodySection(ImapBodySectionKind.FULL, List.of(), peek);
    }
    if (section.equals(SECTION_HEADER)) {
      return new ImapBodySection(ImapBodySectionKind.HEADER, List.of(), peek);
    }
    if (section.equals(SECTION_TEXT)) {
      return new ImapBodySection(ImapBodySectionKind.TEXT, List.of(), peek);
    }
    if (section.startsWith(SECTION_HEADER_FIELDS)) {
      return new ImapBodySection(
        ImapBodySectionKind.HEADER_FIELDS, parseFieldNames(section.substring(SECTION_HEADER_FIELDS.length()), token), peek);
    }
    throw unsupported(token);
  }

  /**
   * (이름 이름 ...) 형식의 필드 이름 목록 - 괄호가 없거나 비었으면 BAD
   */
  private static List<String> parseFieldNames(String fieldList, String token) {
    String trimmedList = fieldList.strip();
    if (!trimmedList.startsWith("(") || !trimmedList.endsWith(")")) {
      throw invalidSyntax(token);
    }
    String names = trimmedList.substring(1, trimmedList.length() - 1).strip();
    if (names.isEmpty() || names.contains("(") || names.contains(")")) {
      throw invalidSyntax(token);
    }
    return List.of(names.split("[ \\t]+"));
  }

  /**
   * 헤더 길이 (빈 줄 포함) - 원문이 빈 줄로 시작하면 2, 빈 줄이 없으면 원문 전체
   */
  private static int headerLength(byte[] rawMessage) {
    if (rawMessage.length >= 2 && rawMessage[0] == '\r' && rawMessage[1] == '\n') {
      return 2;
    }
    for (int index = 0; index + HEADER_END.length <= rawMessage.length; index++) {
      if (Arrays.equals(rawMessage, index, index + HEADER_END.length, HEADER_END, 0, HEADER_END.length)) {
        return index + HEADER_END.length;
      }
    }
    return rawMessage.length;
  }

  /**
   * 이름이 일치하는 (대소문자 무시) 헤더 줄과 그 접힌 연속 줄 (공백·탭으로 시작) + 빈 줄
   */
  private byte[] matchingHeaderFields(byte[] header) {
    ByteArrayOutputStream result = new ByteArrayOutputStream();
    boolean including = false;
    for (String line : new String(header, StandardCharsets.UTF_8).split(LINE_TERMINATOR)) {
      if (line.isEmpty()) {
        break;
      }
      boolean continuation = line.charAt(0) == ' ' || line.charAt(0) == '\t';
      if (!continuation) {
        int colonIndex = line.indexOf(':');
        String name = colonIndex < 0 ? line : line.substring(0, colonIndex).strip();
        including = fieldNames.contains(name.toUpperCase(Locale.ROOT));
      }
      if (including) {
        result.writeBytes((line + LINE_TERMINATOR).getBytes(StandardCharsets.UTF_8));
      }
    }
    result.writeBytes(LINE_TERMINATOR.getBytes(StandardCharsets.UTF_8));
    return result.toByteArray();
  }

  private static MailServerException unsupported(String token) {
    log.warn("[IMAP]: 지원하지 않는 FETCH 본문 섹션입니다 - 항목: {}", token);
    return new MailServerException(ServerErrorCode.IMAP_UNSUPPORTED_FETCH_ITEM);
  }

  private static MailServerException invalidSyntax(String token) {
    log.warn("[IMAP]: FETCH 본문 섹션 형식이 올바르지 않습니다 - 항목: {}", token);
    return new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
  }
}
