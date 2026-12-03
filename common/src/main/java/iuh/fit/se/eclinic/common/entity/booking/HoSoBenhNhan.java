package iuh.fit.se.eclinic.common.entity.booking;

import java.time.LocalDate;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import iuh.fit.se.eclinic.common.entity.CreatableEntity;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.GioiTinh;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.util.MaNguoiBenh;
import iuh.fit.se.eclinic.common.util.TokenNgauNhien;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Hồ sơ bệnh nhân, mang 1 mã người bệnh cố định ({@link #maNguoiBenh}). Lúc đặt lịch, hồ sơ được nhận diện bằng SĐT (bảng
 * so_dien_thoai_ho_so, {@link SoDienThoaiHoSo}) + họ tên chuẩn hoá + ngày sinh: cùng SĐT mà khác họ tên hoặc ngày sinh là
 * người khác. CCCD do bác sĩ ghi sau, lúc khám. {@link #soDienThoai} là SĐT liên hệ chính; mọi SĐT từng dùng cho hồ sơ
 * nằm ở so_dien_thoai_ho_so. {@link #khoaNhanDien} chỉ còn ở dữ liệu cũ, không ghi nữa.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ho_so_benh_nhan")
@AttributeOverride(name = "id", column = @Column(name = "id_ho_so_benh_nhan"))
public class HoSoBenhNhan extends CreatableEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tai_khoan", unique = true)
    private TaiKhoan taiKhoan;

    /** Mã người bệnh cố định, vd {@code BN7KQ4M9XA}; tự sinh lúc tạo hồ sơ ({@link MaNguoiBenh}), không đổi. */
    @Setter(AccessLevel.NONE)
    @Column(name = "ma_nguoi_benh", nullable = false, unique = true, length = 12, updatable = false)
    private String maNguoiBenh;

    /** Chuỗi ngẫu nhiên cho link/QR hồ sơ người bệnh (mã người bệnh đoán được thì không mở được); tự sinh lúc tạo hồ sơ. */
    @Setter(AccessLevel.NONE)
    @Column(name = "ma_token_nguoi_benh", nullable = false, unique = true, length = 64, updatable = false)
    private String maTokenNguoiBenh;

    /** null tới khi bác sĩ / quản trị viên ghi CCCD (đặt lịch không nhận CCCD); 1 CCCD chỉ thuộc 1 hồ sơ. */
    @Column(name = "cccd", unique = true, length = 12)
    private String cccd;

    /**
     * Dữ liệu cũ, không còn đọc hay ghi: khoá nhận diện trẻ chưa có CCCD (SHA-256 của họ tên chuẩn hoá | ngày sinh | CCCD
     * người giám hộ) từ trước khi đặt lịch nhận diện bằng SĐT.
     */
    @Column(name = "khoa_nhan_dien", unique = true, length = 64)
    private String khoaNhanDien;

    @Column(name = "ho_ten", nullable = false, length = 150)
    private String hoTen;

    @Column(name = "ngay_sinh")
    private LocalDate ngaySinh;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "gioi_tinh", length = 10)
    private GioiTinh gioiTinh;

    @Column(name = "so_dien_thoai", nullable = false, length = 20)
    private String soDienThoai;

    @Column(name = "dia_chi", length = 500)
    private String diaChi;

    @Column(name = "so_bao_hiem_y_te", length = 50)
    private String soBaoHiemYTe;

    @Column(name = "tien_su_benh_ly", columnDefinition = "TEXT")
    private String tienSuBenhLy;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "trang_thai_lien_ket", nullable = false, length = 20)
    private TrangThaiLienKet trangThaiLienKet = TrangThaiLienKet.CHUA_LIEN_KET;

    /** Mọi nơi tạo hồ sơ (đặt lịch, hồ sơ của tôi, dữ liệu mẫu) đều nhận mã người bệnh và token QR tại đây. */
    @PrePersist
    void onPrePersist() {
        if (maNguoiBenh == null) {
            maNguoiBenh = MaNguoiBenh.ngauNhien();
        }
        if (maTokenNguoiBenh == null) {
            maTokenNguoiBenh = TokenNgauNhien.tao();
        }
    }

}
