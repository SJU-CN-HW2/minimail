package com.chuseok22.minimail.server;

import com.chuseok22.minimail.server.common.GlobalExceptionHandler;
import com.chuseok22.minimail.server.config.ServerConfig;
import com.chuseok22.minimail.server.database.DataSourceFactory;
import com.chuseok22.minimail.server.database.DatabaseMigrator;
import com.chuseok22.minimail.server.database.TransactionManager;
import com.chuseok22.minimail.server.imap.ImapListener;
import com.chuseok22.minimail.server.mail.JdbcMailRepository;
import com.chuseok22.minimail.server.mail.MailRepository;
import com.chuseok22.minimail.server.mailbox.JdbcMailboxRepository;
import com.chuseok22.minimail.server.mailbox.MailboxRepository;
import com.chuseok22.minimail.server.member.JdbcMemberRepository;
import com.chuseok22.minimail.server.member.MemberRepository;
import com.chuseok22.minimail.server.network.TcpServer;
import com.chuseok22.minimail.server.pop3.Pop3Listener;
import com.chuseok22.minimail.server.smtp.SmtpListener;
import com.zaxxer.hikari.HikariDataSource;
import java.util.List;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 서버 진입점, 설정, 커넥션 풀, 마이그레이션, 저장소 조립
 * 프로토콜 리스너 시작
 *
 * <p>컴퓨터네트워크 과제2 2조, 팀원 백지훈 · 송성조 · 이고은
 *
 * @author 백지훈
 * @author 이고은
 */
@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ServerMain {

  private static final int FAILURE_EXIT_CODE = 1;

  public static void main(String[] arguments) {
    try {
      start();
    } catch (RuntimeException exception) {
      log.error("서버 시작에 실패했습니다.");
      GlobalExceptionHandler.handle(exception);
      System.exit(FAILURE_EXIT_CODE);
    }
  }

  private static void start() {
    ServerConfig config = ServerConfig.fromEnvironment();
    HikariDataSource dataSource = DataSourceFactory.create(config);
    try {
      DatabaseMigrator.migrate(dataSource);
      TransactionManager transactionManager = new TransactionManager(dataSource);
      MemberRepository memberRepository = new JdbcMemberRepository(transactionManager);
      MailRepository mailRepository = new JdbcMailRepository(transactionManager);
      MailboxRepository mailboxRepository = new JdbcMailboxRepository(transactionManager);

      // 각 프로토콜마다 리스너 호출
      List<TcpServer> servers = List.of(
        SmtpListener.start(config,memberRepository,mailboxRepository,mailRepository),
        Pop3Listener.start(config,memberRepository,mailboxRepository,mailRepository,transactionManager),
        ImapListener.start(config, memberRepository, mailRepository, mailboxRepository)
      );

      Runtime.getRuntime().addShutdownHook(new Thread(() -> {
        servers.forEach(TcpServer::stop);
        dataSource.close();
      }));
    } catch (RuntimeException exception) {
      dataSource.close();
      throw exception;
    }
    log.info("서버 시작 준비 완료");
  }
}
