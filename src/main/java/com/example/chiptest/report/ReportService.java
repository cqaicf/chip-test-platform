package com.example.chiptest.report;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * 考点7：研发数据自动化汇总 + 多线程并行生成报表 + 邮件通知。
 *
 * <p>每日定时把"代码量排行 / 缺陷 Top3 / 测试结果"三张 Excel <b>并行生成</b>
 * （充分利用多核，串行 ~15s 压缩到 ~5s），allOf().join() 等全部完成后作为附件邮件推送。
 */
@Slf4j
@Service
public class ReportService {

    private final ExecutorService reportExecutor;
    private final JavaMailSender mailSender;
    private final String recipients;

    public ReportService(@Qualifier("reportExecutor") ExecutorService reportExecutor,
                         JavaMailSender mailSender,
                         @Value("${chip.report.recipients:dev-team@example.com}") String recipients) {
        this.reportExecutor = reportExecutor;
        this.mailSender = mailSender;
        this.recipients = recipients;
    }

    /** 并行生成三张报表。 */
    public List<ReportFile> generateReports() {
        CompletableFuture<ReportFile> codeReport =
                CompletableFuture.supplyAsync(this::genCodeReport, reportExecutor);
        CompletableFuture<ReportFile> bugReport =
                CompletableFuture.supplyAsync(this::genBugTop3Report, reportExecutor);
        CompletableFuture<ReportFile> testReport =
                CompletableFuture.supplyAsync(this::genTestReport, reportExecutor);

        CompletableFuture.allOf(codeReport, bugReport, testReport).join();
        return List.of(codeReport.join(), bugReport.join(), testReport.join());
    }

    /** 生成并发送（邮件发送失败不影响报表生成）。 */
    public List<ReportFile> generateAndSend() {
        List<ReportFile> files = generateReports();
        sendEmail(files);
        return files;
    }

    /** 考点7：每日 9 点定时汇总并邮件推送。 */
    @Scheduled(cron = "0 0 9 * * ?")
    public void dailyReport() {
        log.info("daily report job triggered");
        generateAndSend();
    }

    private void sendEmail(List<ReportFile> files) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(recipients.split(","));
            helper.setSubject("研发效能日报");
            helper.setText("附件为今日代码量排行、缺陷 Top3、测试结果汇总。", false);
            for (ReportFile f : files) {
                helper.addAttachment(f.fileName(), new ByteArrayResource(f.content()));
            }
            mailSender.send(message);
            log.info("daily report email sent to {}", recipients);
        } catch (MailException | jakarta.mail.MessagingException e) {
            // 无 SMTP 环境时仅记录，不阻塞主流程
            log.warn("daily report email not sent ({}): {}", e.getClass().getSimpleName(), e.getMessage());
        }
    }

    private ReportFile genCodeReport() {
        slowWork();
        List<String> headers = List.of("模块", "今日代码量");
        List<List<Object>> rows = List.of(
                List.of("driver", 4200),
                List.of("kernel", 3100),
                List.of("dsp", 2600));
        return new ReportFile("code-volume.xlsx", ExcelBuilder.build("代码量排行", headers, rows));
    }

    private ReportFile genBugTop3Report() {
        slowWork();
        List<String> headers = List.of("排名", "提单人", "严重单数量");
        List<List<Object>> rows = List.of(
                List.of(1, "zhang", 7),
                List.of(2, "li", 5),
                List.of(3, "wang", 3));
        return new ReportFile("bug-top3.xlsx", ExcelBuilder.build("缺陷Top3", headers, rows));
    }

    private ReportFile genTestReport() {
        slowWork();
        List<String> headers = List.of("用例集", "通过", "失败");
        List<List<Object>> rows = List.of(
                List.of("smoke", 120, 2),
                List.of("regression", 980, 13));
        return new ReportFile("test-result.xlsx", ExcelBuilder.build("测试结果", headers, rows));
    }

    /** 模拟单张报表的聚合+渲染耗时。 */
    private void slowWork() {
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
