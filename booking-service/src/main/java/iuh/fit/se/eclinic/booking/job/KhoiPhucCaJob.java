package iuh.fit.se.eclinic.booking.job;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import iuh.fit.se.eclinic.booking.service.NgungCongTacService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Lúc khởi động: khôi phục các ca đã hủy khi bác sĩ ngừng công tác mà bác sĩ nay đã công tác lại (bác sĩ công tác lại
 * trước khi có tính năng khôi phục, hoặc lúc công tác lại booking-service không phản hồi). Chỉ chạy lúc khởi động, không
 * chạy định kỳ: ca bị bỏ qua vì vướng lịch không tự quay lại âm thầm nhiều ngày sau.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KhoiPhucCaJob {

    private final NgungCongTacService ngungCongTacService;

    @EventListener(ApplicationReadyEvent.class)
    public void khiKhoiDong() {
        // Bắt mọi lỗi: khôi phục lỗi chỉ ghi log, service vẫn chạy; lần khởi động sau chạy lại
        try {
            ngungCongTacService.khoiPhucCaConSot();
        } catch (RuntimeException e) {
            log.error("Khôi phục ca đã hủy lúc khởi động thất bại", e);
        }
    }

}
