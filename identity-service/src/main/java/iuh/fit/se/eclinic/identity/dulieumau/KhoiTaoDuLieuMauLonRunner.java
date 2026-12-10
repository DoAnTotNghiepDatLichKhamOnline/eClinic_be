package iuh.fit.se.eclinic.identity.dulieumau;

import java.time.Instant;
import java.time.LocalDate;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Chạy sau {@link KhoiTaoDuLieuMauRunner}: tạo dữ liệu mẫu lớn nếu chưa có, rồi bổ sung ca cho những ngày tới.
 * <p>
 * Chạy nền trên {@link TaskScheduler} của Boot, không chạy trong {@link #run}: readiness (và healthcheck của compose)
 * chỉ thành UP sau khi mọi ApplicationRunner trả về, mà lần bù ca + đặt sẵn tới {@code SEED_SHIFTS_UNTIL} mất vài phút,
 * vượt thời gian chờ healthy của deploy. Scheduler mặc định chỉ có 1 luồng ({@code scheduling-1}) nên phần chạy nền này
 * nối tiếp, không chồng lên các job 00:10 / 00:15 / 03:00: giữ {@code spring.task.scheduling.pool.size} = 1.
 */
@Slf4j
@Component
@Order(3)
@RequiredArgsConstructor
@ConditionalOnBooleanProperty({ "app.du-lieu-mau.bat", "app.du-lieu-mau.lon" })
public class KhoiTaoDuLieuMauLonRunner implements ApplicationRunner {

    private final DuLieuMauLonService duLieuMauLonService;
    private final TaskScheduler taskScheduler;

    @Override
    public void run(ApplicationArguments args) {
        taskScheduler.schedule(this::chayNen, Instant.now());
        log.info("Dữ liệu mẫu lớn chạy nền trên luồng scheduler, service nhận request ngay");
    }

    void chayNen() {
        long batDauNen = System.currentTimeMillis();
        // Bắt mọi lỗi: dữ liệu mẫu hỏng không được làm service ngừng chạy
        try {
            long batDau = System.currentTimeMillis();
            if (duLieuMauLonService.taoDuLieuLon()) {
                log.info("Đã tạo dữ liệu mẫu lớn trong {} ms", System.currentTimeMillis() - batDau);
            }
            log.info("Đã bổ sung {} ca làm việc mẫu lớn", duLieuMauLonService.boSungLichLamViec(LocalDate.now()));
        } catch (RuntimeException e) {
            log.error("Tạo dữ liệu mẫu lớn thất bại, service vẫn chạy bình thường", e);
        }
        // Sau khi đã xếp ca: nâng cấu hình để thử (hạn đặt lịch / xếp ca tới ngày cuối có ca, giờ mỗi tuần, giới hạn
        // lịch mỗi hồ sơ / số điện thoại), rồi đặt sẵn 1 nửa mỗi ca sắp tới
        try {
            log.info("Đã nâng {} quy tắc cấu hình để thử", duLieuMauLonService.nangCauHinhDeThu(LocalDate.now()));
            log.info("Đã đặt sẵn {} lịch hẹn cho ca sắp tới", duLieuMauLonService.lapNuaCaSapToi(LocalDate.now()));
        } catch (RuntimeException e) {
            log.error("Đặt sẵn lịch cho ca sắp tới thất bại, service vẫn chạy bình thường", e);
        }
        // Sau dữ liệu mẫu lớn: dữ liệu mẫu lớn chia lịch hẹn đã qua cho benhnhan01..04, bổ sung trước sẽ thành quá 10
        try {
            log.info("Đã bổ sung {} lần khám mẫu", duLieuMauLonService.boSungLichSuKham(LocalDate.now()));
        } catch (RuntimeException e) {
            log.error("Bổ sung lịch sử khám mẫu thất bại, service vẫn chạy bình thường", e);
        }
        // Sau lịch sử khám (lịch đã qua dùng chung ca và lượt đã mở) và đặt sẵn (lịch sắp tới lấy lượt còn trống)
        try {
            log.info("Đã bổ sung {} lịch hẹn đủ trạng thái",
                    duLieuMauLonService.boSungDuTrangThaiLichHen(LocalDate.now()));
        } catch (RuntimeException e) {
            log.error("Bổ sung lịch hẹn đủ trạng thái thất bại, service vẫn chạy bình thường", e);
        }
        // Sau lịch sử khám: cần lượt khám đã hoàn thành chưa có đánh giá. Trước bước đánh giá theo bác sĩ: bước đó ghi
        // đánh giá 1-2 sao, DB mới mà chạy trước thì bước này (chỉ chạy khi chưa có đánh giá từ 2 sao trở xuống) bỏ qua
        try {
            log.info("Đã bổ sung {} đánh giá mẫu", duLieuMauLonService.boSungDanhGiaDaDang());
        } catch (RuntimeException e) {
            log.error("Bổ sung đánh giá mẫu thất bại, service vẫn chạy bình thường", e);
        }
        // Cuối cùng: mỗi bác sĩ mẫu đủ 4 đánh giá, tính cả đánh giá các bước trên đã ghi
        try {
            log.info("Đã bổ sung {} đánh giá để mỗi bác sĩ có đủ",
                    duLieuMauLonService.boSungDanhGiaMoiBacSi(LocalDate.now()));
        } catch (RuntimeException e) {
            log.error("Bổ sung đánh giá theo bác sĩ thất bại, service vẫn chạy bình thường", e);
        }
        log.info("Dữ liệu mẫu lớn chạy nền xong trong {} ms", System.currentTimeMillis() - batDauNen);
    }

}
