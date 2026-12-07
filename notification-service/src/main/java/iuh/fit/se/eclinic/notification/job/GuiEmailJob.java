package iuh.fit.se.eclinic.notification.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import iuh.fit.se.eclinic.notification.service.EmailService;
import iuh.fit.se.eclinic.notification.service.SmsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Gửi email/SMS đến hạn theo chu kỳ riêng và dọn các hàng đợi đã hoàn tất. */
@Slf4j
@Component
@RequiredArgsConstructor
public class GuiEmailJob {

    private final EmailService emailService;
    private final SmsService smsService;

    @Scheduled(fixedDelayString = "${app.email.chu-ky-gui}", initialDelayString = "${app.email.chu-ky-gui}")
    public void gui() {
        // Bắt mọi lỗi: lần chạy lỗi (DB tạm mất kết nối...) chỉ ghi log, lần sau chạy lại bình thường
        try {
            emailService.guiDangCho();
        } catch (RuntimeException e) {
            log.error("Gửi email đang chờ thất bại", e);
        }
    }

    @Scheduled(fixedDelayString = "${app.sms.chu-ky-gui}", initialDelayString = "${app.sms.chu-ky-gui}")
    public void guiSms() {
        try { smsService.guiDangCho(); }
        catch (RuntimeException e) { log.error("Gửi SMS đang chờ thất bại", e); }
    }

    @Scheduled(cron = "${app.sms.cron-don}")
    public void donSms() {
        try {
            int soDong = smsService.donDaXong();
            log.info("Đã xoá {} SMS đã gửi / đã bỏ quá hạn giữ", soDong);
        } catch (RuntimeException e) { log.error("Xoá SMS đã xong thất bại", e); }
    }

    @Scheduled(cron = "${app.email.cron-don}")
    public void don() {
        try {
            int soDong = emailService.donDaXong();
            log.info("Đã xoá {} email đã gửi / đã bỏ quá hạn giữ", soDong);
        } catch (RuntimeException e) {
            log.error("Xoá email đã xong thất bại", e);
        }
    }

}
