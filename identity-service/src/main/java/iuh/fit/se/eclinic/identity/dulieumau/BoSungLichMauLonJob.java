package iuh.fit.se.eclinic.identity.dulieumau;

import java.time.LocalDate;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 0 giờ 15 mỗi ngày bổ sung ca sáng + ca chiều cho mọi bác sĩ mẫu (1..100) để cửa sổ cuộn luôn có ca, rồi đặt sẵn 1 nửa
 * ca mới, rồi bù trạng thái lịch hẹn còn thiếu của bệnh nhân mẫu (lịch sắp tới đã qua thành không đến hoặc bị người thử
 * huỷ thì đêm sau có lịch sắp tới mới). Khi có dữ liệu mẫu lớn, {@link BoSungLichMauJob} không xếp ca nữa. Chạy trên luồng scheduler duy nhất, nên không
 * chồng lên lần chạy nền lúc khởi động ({@link KhoiTaoDuLieuMauLonRunner}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnBooleanProperty({ "app.du-lieu-mau.bat", "app.du-lieu-mau.lon" })
public class BoSungLichMauLonJob {

    private final DuLieuMauLonService duLieuMauLonService;

    @Scheduled(cron = "0 15 0 * * *")
    public void boSungLichMau() {
        // Bắt mọi lỗi: lần chạy lỗi chỉ ghi log, lần sau (hoặc lần khởi động sau) bổ sung lại
        try {
            log.info("Đã bổ sung {} ca làm việc mẫu lớn", duLieuMauLonService.boSungLichLamViec(LocalDate.now()));
        } catch (RuntimeException e) {
            log.error("Bổ sung ca làm việc mẫu lớn thất bại", e);
        }
        try {
            log.info("Đã nâng {} quy tắc cấu hình để thử", duLieuMauLonService.nangCauHinhDeThu(LocalDate.now()));
            log.info("Đã đặt sẵn {} lịch hẹn cho ca sắp tới", duLieuMauLonService.lapNuaCaSapToi(LocalDate.now()));
        } catch (RuntimeException e) {
            log.error("Đặt sẵn lịch cho ca sắp tới thất bại", e);
        }
        try {
            log.info("Đã bổ sung {} lịch hẹn đủ trạng thái",
                    duLieuMauLonService.boSungDuTrangThaiLichHen(LocalDate.now()));
        } catch (RuntimeException e) {
            log.error("Bổ sung lịch hẹn đủ trạng thái thất bại", e);
        }
    }

}
