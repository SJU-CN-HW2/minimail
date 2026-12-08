package com.chuseok22.minimail.server.imap.executor.fetch;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.imap.command.ImapCommand;
import com.chuseok22.minimail.server.imap.command.ImapSequenceSetKind;
import com.chuseok22.minimail.server.imap.reply.ImapLiteral;
import com.chuseok22.minimail.server.imap.reply.ImapReplyWriter;
import com.chuseok22.minimail.server.imap.session.ImapSessionContext;
import com.chuseok22.minimail.server.imap.session.ImapSessionState;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.network.Session;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * FETCH: 선택한 메일함에서 메시지 번호로 메일의 정보를 가져오는 명령
 * - 메일함을 연 이후 (SELECTED) 사용가능
 * - 인자는 메시지 번호 집합과 가져올 항목 (항목이 하나면 괄호 생략 가능)
 * - 지원 항목: FLAGS, UID, INTERNALDATE, RFC822.SIZE 와 본문 섹션
 *   BODY[] / BODY[HEADER] / BODY[TEXT] / BODY[HEADER.FIELDS (이름 ...)] 와 각각의 BODY.PEEK[...]
 * - 본문 섹션은 literal({n} + 원문 줄)로 응답 끝에 붙임
 * - PEEK 가 아닌 본문 섹션을 읽기·쓰기 메일함에서 읽으면 \Seen 을 켜고 바뀐 FLAGS 를 함께 보냄 (RFC 3501 6.4.5)
 * C: A2 FETCH 1 (FLAGS BODY.PEEK[HEADER.FIELDS (FROM SUBJECT)])
 * S: * 1 FETCH (FLAGS () BODY[HEADER.FIELDS (FROM SUBJECT)] {48}
 * S: From: <sungjo@minimail.test>
 * S: Subject: hello
 * S:
 * S: )
 * S: A2 OK FETCH completed
 * - 메시지 번호는 SELECT 때 보관한 UID 목록의 순서 (1부터)
 * C: A1 FETCH 1:2 (FLAGS UID RFC822.SIZE)
 * S: * 1 FETCH (FLAGS (\Seen) UID 1 RFC822.SIZE 123)
 * S: * 2 FETCH (FLAGS () UID 2 RFC822.SIZE 456)
 * S: A1 OK FETCH completed
 * 번호가 범위를 벗어나거나 형식이 틀리면 -> S: A1 BAD IMAP 명령어에 오류가 있습니다
 * 지원하지 않는 항목이면 -> S: A1 NO 지원하지 않는 FETCH 항목입니다
 *
 * @author 백지훈
 */
@RequiredArgsConstructor
@Slf4j
public class ImapFetchExecutor {

  // INTERNALDATE 형식 ex) " 3-Dec-2026 09:08:07 +0000" (일은 두 자리 공백 채움, RFC 3501 date-time)
  private static final DateTimeFormatter INTERNAL_DATE_FORMATTER =
    DateTimeFormatter.ofPattern("ppd-MMM-yyyy HH:mm:ss Z", Locale.ENGLISH).withZone(ZoneOffset.UTC);

  private final MailRepository mailRepository;

  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command) {
    execute(session, sessionContext, command, ImapSequenceSetKind.MESSAGE_NUMBER);
  }

  /**
   * 번호 집합의 숫자가 무엇을 가리키는지 지정해서 실행 - UID FETCH 는 UID 로 지정
   */
  public void execute(Session session, ImapSessionContext sessionContext, ImapCommand command, ImapSequenceSetKind sequenceSetKind) {
    // 메일함 SELECTED 상태 검증
    sessionContext.requireState(ImapSessionState.SELECTED);
    // 가져올 항목 검증 - 일반 항목과 본문 섹션으로 나눔
    ImapFetchRequest fetchRequest = parseFetchDataItems(command.arguments());
    List<ImapFetchDataItem> fetchDataItems = withRequiredItems(fetchRequest.dataItems(), sequenceSetKind);

    // 번호 집합 -> 메시지 번호 목록 (arguments 첫번째 인자)
    List<Long> uids = sessionContext.getUids();
    List<Integer> messageNumbers = sequenceSetKind.resolve(command.arguments().getFirst(), uids);

    for (int messageNumber : messageNumbers) {
      // 메시지 번호 -> UID -> 메일 (SELECT 이후 다른 세션이 지웠으면 건너뜀)
      long uid = uids.get(messageNumber - 1);
      Optional<Mail> mail = mailRepository.findByMailboxIdAndUid(sessionContext.getMailbox().id(), uid);
      if (mail.isEmpty()) {
        log.warn("[IMAP]: SELECT 이후 삭제된 메일이라 FETCH 에서 건너뜁니다 - 메시지 번호: {}, UID: {}", messageNumber, uid);
        continue;
      }
      writeFetch(session, sessionContext, messageNumber, mail.get(), fetchDataItems, fetchRequest.bodySections());
    }
    ImapReplyWriter.completed(session, command);
  }

  /**
   * 메일 하나의 FETCH 응답
   * 1. 본문 섹션 literal 을 먼저 모두 만듦 (형식 검증이 응답을 쓰기 전에 끝남)
   * 2. 필요하면 \Seen 을 켬 - 그 사이 다른 세션이 지웠으면 건너뜀
   * 3. 일반 항목은 요청 순서대로, literal 은 그 뒤에 씀
   */
  private void writeFetch(Session session, ImapSessionContext sessionContext, int messageNumber, Mail mail,
    List<ImapFetchDataItem> fetchDataItems, List<ImapBodySection> bodySections) {
    List<ImapLiteral> literals = bodySections.stream()
      .map(bodySection -> new ImapLiteral(bodySection.responseName(), bodySection.extract(mail.rawMessage())))
      .toList();

    Mail fetchedMail = mail;
    List<ImapFetchDataItem> responseItems = fetchDataItems;
    if (marksSeen(sessionContext, mail, bodySections)) {
      Optional<Mail> seenMail = markSeen(mail);
      if (seenMail.isEmpty()) {
        log.warn("[IMAP]: \\Seen 을 켜기 전에 삭제된 메일이라 FETCH 에서 건너뜁니다 - 메시지 번호: {}, UID: {}", messageNumber, mail.uid());
        return;
      }
      fetchedMail = seenMail.get();
      responseItems = withFlagsFirst(fetchDataItems);
    }

    String fetchValues = fetchValues(responseItems, fetchedMail);
    if (literals.isEmpty()) {
      ImapReplyWriter.fetch(session, messageNumber, fetchValues);
      return;
    }
    ImapReplyWriter.fetchWithLiterals(session, messageNumber, fetchValues, literals);
  }

  /**
   * PEEK 가 아닌 본문 섹션을 읽기·쓰기 메일함에서 아직 안 읽은 메일에 요청했을 때만 \Seen 을 켬
   */
  private boolean marksSeen(ImapSessionContext sessionContext, Mail mail, List<ImapBodySection> bodySections) {
    boolean readsWithoutPeek = bodySections.stream().anyMatch(bodySection -> !bodySection.peek());
    return readsWithoutPeek && !sessionContext.isReadOnly() && !mail.seen();
  }

  /**
   * \Seen 을 켠 메일 - 다른 세션이 이미 지웠으면 empty
   */
  private Optional<Mail> markSeen(Mail mail) {
    try {
      mailRepository.updateFlags(mail.id(), true, mail.deleted());
    } catch (MailServerException exception) {
      if (exception.getErrorCode() == ServerErrorCode.MAIL_NOT_FOUND) {
        return Optional.empty();
      }
      throw exception;
    }
    return Optional.of(new Mail(mail.id(), mail.mailboxId(), mail.uid(), mail.rawMessage(), mail.sizeOctets(),
      mail.receivedAt(), true, mail.deleted()));
  }

  /**
   * \Seen 을 이번에 켠 메일은 FLAGS 를 요청하지 않았어도 바뀐 FLAGS 를 맨 앞에 보냄
   */
  private List<ImapFetchDataItem> withFlagsFirst(List<ImapFetchDataItem> fetchDataItems) {
    if (fetchDataItems.contains(ImapFetchDataItem.FLAGS)) {
      return fetchDataItems;
    }
    List<ImapFetchDataItem> responseItems = new ArrayList<>();
    responseItems.add(ImapFetchDataItem.FLAGS);
    responseItems.addAll(fetchDataItems);
    return List.copyOf(responseItems);
  }

  /**
   * UID FETCH 는 UID 를 요청하지 않았어도 응답에 UID 를 포함해야 함 (RFC 3501 6.4.8) - 없으면 마지막에 추가
   */
  private List<ImapFetchDataItem> withRequiredItems(List<ImapFetchDataItem> fetchDataItems, ImapSequenceSetKind sequenceSetKind) {
    if (sequenceSetKind != ImapSequenceSetKind.UID || fetchDataItems.contains(ImapFetchDataItem.UID)) {
      return fetchDataItems;
    }
    List<ImapFetchDataItem> requiredItems = new ArrayList<>(fetchDataItems);
    requiredItems.add(ImapFetchDataItem.UID);
    return List.copyOf(requiredItems);
  }

  /**
   * 인자 형식 검증 후 가져올 항목 추출
   * 형식: 번호집합 항목 / 번호집합 ( 항목 항목 ... ) -> 형식이 틀리면 BAD, 지원하지 않는 항목이면 NO
   */
  private ImapFetchRequest parseFetchDataItems(List<String> arguments) {
    List<String> itemTokens;
    if (arguments.size() >= 2 && "(".equals(arguments.get(1))) {
      // 괄호 형식 - 최소 4개 (번호집합, 여는 괄호, 항목 1개, 닫는 괄호)
      if (arguments.size() < 4 || !")".equals(arguments.getLast())) {
        throw invalidSyntax(arguments);
      }
      itemTokens = arguments.subList(2, arguments.size() - 1);
    } else {
      // 항목 하나 형식 - 정확히 2개 (번호집합, 항목)
      if (arguments.size() != 2) {
        throw invalidSyntax(arguments);
      }
      itemTokens = arguments.subList(1, 2);
    }
    List<ImapFetchDataItem> dataItems = new ArrayList<>();
    List<ImapBodySection> bodySections = new ArrayList<>();
    for (String itemToken : itemTokens) {
      Optional<ImapBodySection> bodySection = ImapBodySection.parse(itemToken);
      if (bodySection.isPresent()) {
        bodySections.add(bodySection.get());
      } else {
        dataItems.add(ImapFetchDataItem.from(itemToken));
      }
    }
    return new ImapFetchRequest(dataItems, bodySections);
  }

  private MailServerException invalidSyntax(List<String> arguments) {
    log.warn("[IMAP]: FETCH 인자 형식이 올바르지 않습니다 - 인자: {}", arguments);
    return new MailServerException(ServerErrorCode.IMAP_INVALID_SYNTAX);
  }

  /**
   * 요청한 순서대로 "항목 값" 이어붙임 ex) FLAGS (\Seen) UID 1
   */
  private String fetchValues(List<ImapFetchDataItem> fetchDataItems, Mail mail) {
    return fetchDataItems.stream()
      .map(fetchDataItem -> fetchDataItem.getToken() + " " + fetchValue(fetchDataItem, mail))
      .collect(Collectors.joining(" "));
  }

  /**
   * 항목별 값 계산
   */
  private String fetchValue(ImapFetchDataItem fetchDataItem, Mail mail) {
    return switch (fetchDataItem) {
      case FLAGS -> ImapReplyWriter.flagList(mail.seen(), mail.deleted());
      case UID -> String.valueOf(mail.uid());
      case INTERNALDATE -> ImapReplyWriter.quoted(INTERNAL_DATE_FORMATTER.format(mail.receivedAt()));
      case RFC822_SIZE -> String.valueOf(mail.sizeOctets());
    };
  }
}
