package iuh.fit.se.eclinic.booking.service;

import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.response.YeuCauGopHoSoResponse;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;

/**
 * Gộp 2 hồ sơ bệnh nhân trùng CCCD: hồ sơ đang giữ số CCCD ở lại, hồ sơ chưa có CCCD vừa được nhập số đó bị gộp vào rồi
 * xoá. 2 hồ sơ thuộc 2 tài khoản khác nhau thì chờ quản trị viên duyệt.
 */
public interface GopHoSoBenhNhanService {

    /**
     * Sửa hồ sơ {@code idBiGop} theo {@code request} (trừ số CCCD, đang thuộc hồ sơ {@code idGiu}) rồi gộp vào
     * {@code idGiu}; cả 2 hồ sơ có tài khoản thì chỉ thêm yêu cầu gộp chờ duyệt. Chạy trong transaction của bên gọi.
     *
     * @param idLichHen lịch hẹn bác sĩ đang khám; null khi quản trị viên sửa
     */
    KetQuaSuaHoSo suaRoiGop(Long idGiu, Long idBiGop, SuaHoSoBenhNhanRequest request, LoaiNguoiThucHien loai,
            Long idTaiKhoan, Long idLichHen);

    /**
     * Bệnh nhân tự nhập CCCD {@code cccd} cho hồ sơ của mình ({@code idBiGop}, chưa có CCCD) mà số đó thuộc hồ sơ
     * {@code idGiu}: không bao giờ gộp ngay (số tự khai chưa được kiểm chứng, gộp sẽ trao lịch sử khám của hồ sơ kia cho tài
     * khoản này), chỉ thêm 1 yêu cầu CHO_DUYET (người yêu cầu TAI_KHOAN) cho quản trị viên. Khoá SĐT rồi 2 hồ sơ như khi gộp.
     * Chạy trong transaction của bên gọi; hồ sơ {@code idBiGop} trong persistence context được đọc lại sau khi khoá.
     */
    void yeuCauGopChoDuyet(Long idGiu, Long idBiGop, String cccd, Long idTaiKhoan);

    /** Quản trị viên duyệt: gộp ngay, hồ sơ giữ giữ tài khoản của nó, tài khoản của hồ sơ bị gộp không còn hồ sơ. */
    void duyet(Long idYeuCau, Long idQuanTri);

    /** Quản trị viên từ chối: 2 hồ sơ giữ nguyên. */
    void tuChoi(Long idYeuCau, String lyDo, Long idQuanTri);

    /** Yêu cầu gộp đang chờ duyệt, cũ nhất trước. */
    TrangDuLieu<YeuCauGopHoSoResponse> choDuyet(int trang, int kichThuoc);

}
