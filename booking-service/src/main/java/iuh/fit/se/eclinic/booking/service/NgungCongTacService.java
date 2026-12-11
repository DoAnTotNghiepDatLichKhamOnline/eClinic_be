package iuh.fit.se.eclinic.booking.service;

import iuh.fit.se.eclinic.booking.dto.response.KetQuaHuyCaCuaBacSiResponse;
import iuh.fit.se.eclinic.booking.dto.response.KetQuaKhoiPhucCaResponse;

/** Phần của booking-service khi 1 bác sĩ ngừng công tác / công tác lại (catalog-service gọi qua API nội bộ). */
public interface NgungCongTacService {

    /** Hủy mọi ca chưa bắt đầu của bác sĩ, mỗi ca 1 transaction, như quản trị viên hủy từng ca. */
    KetQuaHuyCaCuaBacSiResponse huyCaSapToi(Long idBacSi, Long idTaiKhoanQuanTri, String lyDo);

    /**
     * Bác sĩ vừa công tác lại: khôi phục các ca chưa kết thúc đã hủy khi bác sĩ ngừng công tác, mỗi ca 1 transaction.
     * Ca vướng lịch (bác sĩ trùng giờ, ngày nghỉ, hết phòng, vượt giờ làm tuần) được bỏ qua và liệt kê.
     */
    KetQuaKhoiPhucCaResponse khoiPhucCa(Long idBacSi, Long idTaiKhoanQuanTri);

    /**
     * Sửa chữa lúc khởi động: khôi phục ca của mọi bác sĩ đã công tác lại mà ca còn bị hủy (bác sĩ công tác lại trước khi
     * có tính năng này, hoặc lần khôi phục khi công tác lại không gọi được booking-service). Chạy lại không làm gì thêm.
     */
    void khoiPhucCaConSot();

}
