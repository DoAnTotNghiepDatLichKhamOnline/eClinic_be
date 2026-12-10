package iuh.fit.se.eclinic.identity.dulieumau;

import java.time.LocalDate;

/** Thêm khoảng 100 dòng mỗi bảng để thử / demo (chỉ có khi app.du-lieu-mau.bat và .lon cùng bằng true). */
public interface DuLieuMauLonService {

    /** Tạo toàn bộ dữ liệu mẫu lớn trong 1 transaction; đã tạo rồi hoặc chưa có quản trị viên thì trả false. */
    boolean taoDuLieuLon();

    /**
     * Bổ sung ca sáng + ca chiều còn thiếu mỗi ngày (cả Chủ nhật) của mọi bác sĩ mẫu (1..100) từ {@code tuNgay} tới
     * {@link DuLieuMauProperties#denNgayXepCa}, kèm khung giờ. Không tạo gì vào ngày nghỉ của bệnh viện hay ngày bác sĩ có
     * ca đã huỷ, không trùng giờ ca khác của bác sĩ hoặc của phòng. Mỗi 7 ngày 1 transaction. Trả số ca đã tạo.
     */
    int boSungLichLamViec(LocalDate tuNgay);

    /**
     * Thêm lần khám đã hoàn thành (kèm hồ sơ bệnh án, đơn thuốc, ngày tái khám) để mỗi hồ sơ bệnh nhân mẫu
     * ({@code benhnhanNN@eclinic.local}) có đủ 10 hồ sơ bệnh án; hồ sơ đã đủ thì bỏ qua. Hồ sơ bệnh án cũ chưa có ngày tái
     * khám và chưa từng sửa được thêm ngày tái khám. Trả số lần khám đã thêm.
     */
    int boSungLichSuKham(LocalDate homNay);

    /**
     * Hồ sơ của chính mỗi tài khoản bệnh nhân mẫu {@code benhnhanNN@eclinic.local} đang {@code DA_KICH_HOAT} có ít nhất 1
     * lịch hẹn ở mỗi trạng thái: {@code DA_XAC_NHAN} còn sắp tới, {@code DA_HUY}, {@code BI_TU_CHOI},
     * {@code QUAN_TRI_HUY}, {@code KHONG_DEN}, {@code DA_HUY_DO_DOI_LICH} (kèm lịch mới đã đổi sang); {@code DA_HOAN_THANH}
     * do {@link #boSungLichSuKham} lo. Chỉ tạo trạng thái còn thiếu của từng hồ sơ, nên chạy lại không thêm gì. Trả số
     * lịch hẹn đã tạo.
     */
    int boSungDuTrangThaiLichHen(LocalDate homNay);

    /**
     * Mỗi ca đang hoạt động từ {@code homNay} của bác sĩ mẫu ({@code bacsiNN@eclinic.local}) có đủ 1 nửa
     * {@code so_benh_nhan_toi_da} lịch hẹn còn hiệu lực (tính cả lịch đã có), bằng lịch đã xác nhận của các hồ sơ khách
     * không tài khoản; nửa còn lại để thử đặt lịch. Cả ca sáng lẫn ca chiều, tới ngày cuối có ca; mỗi 7 ngày 1
     * transaction. Lịch thêm không nhắc lịch. Trả số lịch hẹn đã thêm.
     */
    int lapNuaCaSapToi(LocalDate homNay);

    /**
     * Nâng cấu hình để thử: hạn đặt lịch trước và hạn xếp ca trước để tới được {@code app.du-lieu-mau.den-ngay}, số giờ
     * tối đa mỗi tuần và 2 giới hạn lịch còn hiệu lực mỗi hồ sơ / mỗi số điện thoại. Ghi lịch sử như 1 lần quản trị viên
     * lưu; không bao giờ hạ. Chưa có dòng cấu hình thì bỏ qua. Trả số quy tắc đã nâng.
     */
    int nangCauHinhDeThu(LocalDate homNay);

    /**
     * Thêm 35 đánh giá (15 đánh giá 1-2 sao) cho lượt khám đã hoàn thành chưa có đánh giá, để thử bộ lọc và tổng quan
     * đánh giá của quản trị viên. Chạy 1 lần: đã có đánh giá từ 2 sao trở xuống thì bỏ qua, không đụng dữ liệu thật. Trả
     * số đánh giá đã thêm.
     */
    int boSungDanhGiaDaDang();

    /**
     * Mỗi bác sĩ mẫu ({@code bacsiNN@eclinic.local}) có ít nhất {@code SO_DANH_GIA_TOI_THIEU_MOI_BAC_SI} = 4 đánh giá,
     * tính cả đánh giá đã bị ẩn. Thiếu thì đánh giá trước các lượt khám đã hoàn thành chưa có đánh giá của hồ sơ chính
     * các tài khoản {@code benhnhanNN@eclinic.local} đang {@code DA_KICH_HOAT} (mỗi hồ sơ vẫn còn ít nhất 3 lượt chưa đánh
     * giá để thử), rồi mới tạo lượt khám đã hoàn thành mới (kèm hồ sơ bệnh án, đơn thuốc đúng chuyên khoa của bác sĩ).
     * Mỗi tài khoản đánh giá 1 bác sĩ nhiều nhất 1 lần, người viết là chủ hồ sơ. Số sao theo mẫu riêng của từng nhóm bác
     * sĩ ({@code so % 5}), nên điểm trung bình khác nhau giữa các bác sĩ. Chạy lại không thêm gì. Trả số đánh giá đã thêm.
     */
    int boSungDanhGiaMoiBacSi(LocalDate homNay);

}
