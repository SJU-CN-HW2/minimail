package com.chuseok22.minimail.client.mymailbox;

import com.chuseok22.minimail.client.common.ExchangePrinter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Scanner;
import lombok.RequiredArgsConstructor;

/**
 * 내 메일함 화면의 입력. 안내를 보이고 한 줄을 읽는다. 잘못된 입력은 안내 후 다시 묻고, 입력이 끝나면(EOF) 빈 값을 돌려준다.
 * 메뉴·계정·메일 선택은 숫자만 받는다(한글 입력기가 켜져 있어도 숫자는 그대로 입력된다).
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
public class ConsolePrompt {

  private static final String NUMBER_SEPARATOR = "[,\\s]+";

  private final Scanner scanner;
  private final ExchangePrinter printer;

  /** {@code minimum}~{@code maximum} 사이 숫자 하나를 읽는다. */
  public OptionalInt readNumber(String prompt, int minimum, int maximum) {
    while (true) {
      Optional<String> input = readLine(prompt);
      if (input.isEmpty()) {
        return OptionalInt.empty();
      }
      OptionalInt number = parseNumber(input.get(), minimum, maximum);
      if (number.isPresent()) {
        return number;
      }
      printer.printNotice(
          String.format(Locale.ROOT, MyMailboxConstant.NUMBER_RANGE_NOTICE_FORMAT, minimum, maximum));
    }
  }

  /** 쉼표나 공백으로 구분한 숫자 목록을 읽는다(중복 제거, 입력 순서 유지). 입력이 끝나면 빈 목록이다. */
  public List<Integer> readNumberList(String prompt, int minimum, int maximum) {
    while (true) {
      Optional<String> input = readLine(prompt);
      if (input.isEmpty()) {
        return List.of();
      }
      Optional<List<Integer>> numbers = parseNumberList(input.get(), minimum, maximum);
      if (numbers.isPresent()) {
        return numbers.get();
      }
      printer.printNotice(
          String.format(Locale.ROOT, MyMailboxConstant.NUMBER_LIST_NOTICE_FORMAT, minimum, maximum));
    }
  }

  /** 글자 한 줄을 읽는다. 빈 입력이면 기본값, 입력이 끝나면 빈 값이다. */
  public Optional<String> readTextOrDefault(String prompt, String defaultValue) {
    return readLine(prompt).map(text -> text.isEmpty() ? defaultValue : text);
  }

  /** 안내를 보이고 한 줄을 읽어 앞뒤 공백을 지운다. 입력이 끝났으면 빈 값이다. */
  public Optional<String> readLine(String prompt) {
    printer.printNotice(prompt);
    if (!scanner.hasNextLine()) {
      return Optional.empty();
    }
    return Optional.of(scanner.nextLine().strip());
  }

  private static OptionalInt parseNumber(String text, int minimum, int maximum) {
    try {
      int number = Integer.parseInt(text);
      return number >= minimum && number <= maximum ? OptionalInt.of(number) : OptionalInt.empty();
    } catch (NumberFormatException exception) {
      return OptionalInt.empty();
    }
  }

  private static Optional<List<Integer>> parseNumberList(String text, int minimum, int maximum) {
    if (text.isEmpty()) {
      return Optional.empty();
    }
    List<Integer> numbers = new ArrayList<>();
    for (String token : text.split(NUMBER_SEPARATOR)) {
      OptionalInt number = parseNumber(token, minimum, maximum);
      if (number.isEmpty()) {
        return Optional.empty();
      }
      if (!numbers.contains(number.getAsInt())) {
        numbers.add(number.getAsInt());
      }
    }
    return Optional.of(List.copyOf(numbers));
  }
}
