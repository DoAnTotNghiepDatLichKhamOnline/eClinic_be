package iuh.fit.se.eclinic.chatbot.dto.response;

import java.util.List;

/**
 * Gợi ý kèm câu trả lời, do server dựng từ kết quả tra cứu để frontend vẽ thẻ bác sĩ, khung giờ.
 *
 * @param lichHenDaDat  lịch chatbot vừa đặt cho người chat trong tin nhắn này; null ở tin nhắn cũ (JSON chưa có trường)
 * @param chonNgayKhac  nút "chọn ngày khác" tới trang đặt lịch điền sẵn theo lịch cũ, khi chatbot không đặt được lịch
 *                      tái khám / đặt lại lịch; null ở tin nhắn cũ
 * @param deXuatDatLai  khung chatbot đề xuất để đặt lại 1 lịch không đến, CHƯA đặt; null ở tin nhắn cũ
 */
public record GoiYResponse(ChuyenKhoa chuyenKhoa, List<BacSi> bacSi, List<LichKham> lichKham,
        List<LichHenCuaToi> lichHenCuaToi, List<LanKham> lanKham, LichHenCuaToi lichHenDaDat,
        ChonNgayKhac chonNgayKhac, DeXuatDatLai deXuatDatLai) {

    /** Câu trả lời này có kèm dữ liệu cá nhân của người chat (kể cả khi tra cứu ra danh sách rỗng). */
    public boolean coDuLieuCaNhan() {
        return lichHenCuaToi != null || lanKham != null || lichHenDaDat != null || chonNgayKhac != null
                || deXuatDatLai != null;
    }

    /**
     * Dữ liệu cho link trang đặt lịch điền sẵn theo lịch cũ; frontend dựng URL ({@code buildVisitBookingPath}).
     *
     * @param loai        "followup" (tái khám) hoặc "rebook" (đặt lại lịch không đến)
     * @param maPhieuKham token phiếu khám của lịch cũ
     * @param somNhat     trang đặt lịch lấy ngày trống gần nhất của bác sĩ
     */
    public record ChonNgayKhac(String loai, String maPhieuKham, String maTraCuu, Long idBacSi, boolean somNhat) {
    }

    /** Khung đề xuất để đặt lại 1 lịch không đến: bác sĩ cũ, ngày trống gần nhất, khung sớm nhất. Giờ dạng ISO. */
    public record DeXuatDatLai(String maTraCuu, Long idBacSi, String hoTenBacSi, String tenChuyenKhoa, String ngay,
            String gioBatDauKhung, String gioKetThucKhung, String tenPhong, String tang) {
    }

    public record ChuyenKhoa(Long id, String ten) {
    }

    public record BacSi(Long id, String hoTen, String hocVi, String chucVu, String anhDaiDien, String ngaySomNhat,
            long soChoConLai) {
    }

    /** 1 ca làm việc còn chỗ. */
    public record LichKham(Long idBacSi, String hoTenBacSi, Long idLichLamViec, String ngay, String tenPhong,
            String tang, List<KhungGio> khungGio) {
    }

    /** 1 lịch hẹn sắp tới của người chat, như 1 dòng "lịch hẹn của tôi" thu gọn. */
    public record LichHenCuaToi(String maPhieuKham, String maTraCuu, String linkPhieuKham, String trangThai, String ngay,
            String gioBatDauKhung, String gioKetThucKhung, String hoTenBacSi, String tenChuyenKhoa, String tenPhong,
            String tang, String hoTenBenhNhan, boolean laBanThan, boolean canDoiLich) {
    }

    /** 1 lượt đã khám của người chat. */
    public record LanKham(String maPhieuKham, String maTraCuu, String ngay, String hoTenBacSi, String tenChuyenKhoa,
            String hoTenBenhNhan, boolean laBanThan, String ngayTaiKhamDeXuat) {
    }

    /** Khung 1 giờ còn chỗ; giờ dạng ISO như API khung giờ ({@code 2026-10-14T08:00:00}). */
    public record KhungGio(String gioBatDau, String gioKetThuc, int soChoConLai) {
    }

}
