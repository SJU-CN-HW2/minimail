package com.chuseok22.minimail.server.pop3.session;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.mailbox.Mailbox;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;
import lombok.Getter;

/**
 * @author 이고은
 */
public class Pop3Maildrop {

  private static final int FIRST_MESSAGE_NUMBER = 1;

  @Getter private final Mailbox mailbox;
  private final List<Mail> mails;
  private final Set<Integer> deletedMessageNumbers = new TreeSet<>();

  public Pop3Maildrop(Mailbox mailbox, List<Mail> mails) {
    this.mailbox = mailbox;
    this.mails = List.copyOf(mails);
  }

  public int messageCount() {
    return mails.size() - deletedMessageNumbers.size();
  }

  public long totalOctets() {
    return visibleMessageNumbers().stream()
        .mapToLong(messageNumber -> mailAt(messageNumber).sizeOctets())
        .sum();
  }

  public List<Integer> visibleMessageNumbers() {
    return IntStream.rangeClosed(FIRST_MESSAGE_NUMBER, mails.size())
        .filter(messageNumber -> !deletedMessageNumbers.contains(messageNumber))
        .boxed()
        .toList();
  }

  public Mail find(int messageNumber) {
    if (messageNumber < FIRST_MESSAGE_NUMBER || messageNumber > mails.size()
        || deletedMessageNumbers.contains(messageNumber)) {
      throw new MailServerException(ServerErrorCode.POP3_MESSAGE_NOT_FOUND);
    }
    return mailAt(messageNumber);
  }

  public void markDeleted(int messageNumber) {
    find(messageNumber);
    deletedMessageNumbers.add(messageNumber);
  }

  public void resetDeleted() {
    deletedMessageNumbers.clear();
  }

  public List<Mail> markedMails() {
    return deletedMessageNumbers.stream().map(this::mailAt).toList();
  }

  private Mail mailAt(int messageNumber) {
    return mails.get(messageNumber - FIRST_MESSAGE_NUMBER);
  }
}
