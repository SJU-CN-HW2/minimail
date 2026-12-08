package com.chuseok22.minimail.client.mymailbox;

import com.chuseok22.minimail.client.imap.ImapResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 내 메일함 화면이 다음 선택지를 만들 때 필요한 값만 IMAP 응답에서 읽는다.
 *
 * @author 백지훈
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ImapResponseReader {

  // * LIST (속성) 구분자 이름 - 구분자는 NIL 또는 따옴표 문자열, 이름은 따옴표 문자열 또는 atom
  private static final Pattern LIST_LINE =
      Pattern.compile("^\\* LIST \\([^)]*\\) (?:NIL|\"(?:[^\"\\\\]|\\\\.)*\") (.+)$");
  private static final Pattern EXISTS_LINE = Pattern.compile("^\\* (\\d+) EXISTS$");
  private static final String QUOTE = "\"";

  /** LIST 응답의 메일함 이름 목록. 따옴표 문자열이면 따옴표와 이스케이프를 푼다. */
  public static List<String> mailboxNames(ImapResponse listResponse) {
    List<String> names = new ArrayList<>();
    for (String line : listResponse.lines()) {
      Matcher matcher = LIST_LINE.matcher(line);
      if (matcher.matches()) {
        names.add(unquote(matcher.group(1)));
      }
    }
    return List.copyOf(names);
  }

  /** SELECT 응답의 {@code * n EXISTS} 값. 없으면 0이다. */
  public static int existsCount(ImapResponse selectResponse) {
    int count = 0;
    for (String line : selectResponse.lines()) {
      Matcher matcher = EXISTS_LINE.matcher(line);
      if (matcher.matches()) {
        count = Integer.parseInt(matcher.group(1));
      }
    }
    return count;
  }

  /** 메일함 이름을 IMAP 따옴표 문자열로 만든다. 큰따옴표와 역슬래시는 앞에 역슬래시를 붙인다. */
  public static String quoted(String mailboxName) {
    return QUOTE + mailboxName.replace("\\", "\\\\").replace(QUOTE, "\\" + QUOTE) + QUOTE;
  }

  private static String unquote(String value) {
    if (value.length() < 2 || !value.startsWith(QUOTE) || !value.endsWith(QUOTE)) {
      return value;
    }
    StringBuilder unquoted = new StringBuilder();
    String inner = value.substring(1, value.length() - 1);
    for (int index = 0; index < inner.length(); index++) {
      char character = inner.charAt(index);
      if (character == '\\' && index + 1 < inner.length()) {
        index++;
        character = inner.charAt(index);
      }
      unquoted.append(character);
    }
    return unquoted.toString();
  }
}
