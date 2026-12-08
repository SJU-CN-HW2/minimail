package com.chuseok22.minimail.server.pop3.session;

import com.chuseok22.minimail.server.common.MailServerException;
import com.chuseok22.minimail.server.common.ServerErrorCode;
import com.chuseok22.minimail.server.database.TransactionManager;
import com.chuseok22.minimail.server.mail.Mail;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.Mailbox;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.Member;
import com.chuseok22.minimail.server.member.MemberRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;

/**
 * @author 이고은
 */
@RequiredArgsConstructor
public class Pop3MailStore {

  private static final String MAILDROP_NAME = "INBOX";

  private final MemberRepository memberRepository;
  private final MailboxRepository mailboxRepository;
  private final MailRepository mailRepository;
  private final TransactionManager transactionManager;

  public Pop3Maildrop openMaildrop(String address, String password) {
    Member member = memberRepository.findByAddress(address)
        .filter(found -> found.password().equals(password))
        .orElseThrow(() -> new MailServerException(ServerErrorCode.POP3_AUTHENTICATION_FAILED));
    Mailbox inbox = mailboxRepository.findByMemberIdAndName(member.id(), MAILDROP_NAME)
        .orElseThrow(() -> new MailServerException(ServerErrorCode.MAILBOX_NOT_FOUND));
    return new Pop3Maildrop(inbox, mailRepository.findAllByMailboxId(inbox.id()));
  }

  public void deleteMarked(Pop3Maildrop maildrop) {
    List<Mail> markedMails = maildrop.markedMails();
    if (markedMails.isEmpty()) {
      return;
    }
    transactionManager.executeWithoutResult(() -> {
      for (Mail mail : markedMails) {
        mailRepository.updateFlags(mail.id(), mail.seen(), true);
      }
      mailRepository.deleteMarkedAsDeleted(maildrop.getMailbox().id());
    });
  }
}
