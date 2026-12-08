package com.chuseok22.minimail.server.smtp.command;

import java.util.Locale;
import java.util.Optional;

/**
 * @author 송성조
 */
public class SmtpCommandParser {

  private static final String PATH_START = "<";
  private static final String PATH_END = ">";
  private static final String ADDRESS_SEPARATOR = "@";

  /**
   * 첫 공백 기준으로 명령어/인자를 나눔, 모르는 명령이면 빈 값을 돌려줌
   */
  public Optional<SmtpCommand> parse(String line) {
    String trimmedLine = line.strip();
    int spaceIndex = trimmedLine.indexOf(' ');
    String name = spaceIndex < 0 ? trimmedLine : trimmedLine.substring(0, spaceIndex);
    String argument = spaceIndex < 0 ? "" : trimmedLine.substring(spaceIndex + 1).strip();
    return SmtpCommandType.from(name).map(commandType -> new SmtpCommand(commandType, argument));
  }

  /**
   * "FROM:<a@b>" -> "a@b", 형식이 틀리면 빈 값을 돌려줌
   */
  public Optional<String> extractPath(String argument, String prefix) {
    if (!argument.toUpperCase(Locale.ROOT).startsWith(prefix)) {
      return Optional.empty();
    }
    String path = argument.substring(prefix.length()).strip();
    if (!path.startsWith(PATH_START) || !path.endsWith(PATH_END)) {
      return Optional.empty();
    }
    return Optional.of(path.substring(PATH_START.length(), path.length() - PATH_END.length()));
  }

  public boolean isAddress(String path) {
    int separatorIndex = path.indexOf(ADDRESS_SEPARATOR);
    return separatorIndex > 0 && separatorIndex < path.length() - 1;
  }
}
