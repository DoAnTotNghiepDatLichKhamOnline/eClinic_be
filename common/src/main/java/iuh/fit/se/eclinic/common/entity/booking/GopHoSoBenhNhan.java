package iuh.fit.se.eclinic.common.entity.booking;

import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import iuh.fit.se.eclinic.common.entity.CreatableEntity;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;
import iuh.fit.se.eclinic.common.enums.TrangThaiGopHoSo;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Gộp 2 hồ sơ bệnh nhân trùng CCCD (V51): hồ sơ giữ ({@link #hoSoGiu}) đang có số CCCD, hồ sơ bị gộp
 * ({@link #idHoSoBiGop}) chưa có CCCD và bị xoá khi gộp. 1 dòng có 3 vai trò:
 * <ul>
 * <li>nhật ký: mỗi lần gộp 1 dòng {@code DA_GOP}, kèm ảnh chụp JSON 2 hồ sơ trước khi gộp;</li>
 * <li>bí danh: mã người bệnh và token QR của hồ sơ bị gộp trỏ về hồ sơ giữ, để mã / QR cũ vẫn mở được;</li>
 * <li>hàng chờ: 2 hồ sơ thuộc 2 tài khoản khác nhau chờ quản trị viên duyệt ({@code CHO_DUYET}).</li>
 * </ul>
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "gop_ho_so_benh_nhan")
@AttributeOverride(name = "id", column = @Column(name = "id_gop_ho_so"))
public class GopHoSoBenhNhan extends CreatableEntity {

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "trang_thai", nullable = false, length = 20)
    private TrangThaiGopHoSo trangThai;

    /** Hồ sơ đang giữ số CCCD, ở lại sau khi gộp. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ho_so_giu", nullable = false)
    private HoSoBenhNhan hoSoGiu;

    /** Hồ sơ chưa có CCCD; không phải quan hệ vì hồ sơ này bị xoá khi gộp. */
    @Column(name = "id_ho_so_bi_gop", nullable = false)
    private Long idHoSoBiGop;

    @Column(name = "cccd", nullable = false, length = 12)
    private String cccd;

    /** Mã người bệnh của hồ sơ bị gộp, ghi lúc gộp: bí danh của hồ sơ giữ. */
    @Column(name = "ma_nguoi_benh_bi_gop", unique = true, length = 12)
    private String maNguoiBenhBiGop;

    /** Token QR của hồ sơ bị gộp, ghi lúc gộp: bí danh của hồ sơ giữ. */
    @Column(name = "ma_token_nguoi_benh_bi_gop", unique = true, length = 64)
    private String maTokenNguoiBenhBiGop;

    /** Ảnh chụp JSON 2 hồ sơ ngay trước khi gộp. */
    @Column(name = "du_lieu_truoc_gop", columnDefinition = "TEXT")
    private String duLieuTruocGop;

    /** BAC_SI hoặc QUAN_TRI_VIEN: ai nhập số CCCD. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "loai_nguoi_yeu_cau", nullable = false, length = 20)
    private LoaiNguoiThucHien loaiNguoiYeuCau;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tai_khoan_yeu_cau", nullable = false)
    private TaiKhoan taiKhoanYeuCau;

    /** Lịch hẹn bác sĩ đang khám lúc nhập số CCCD; null khi quản trị viên sửa hồ sơ. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_lich_hen")
    private LichHen lichHen;

    /** Quản trị viên đã duyệt / từ chối; null khi gộp ngay hoặc còn chờ. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tai_khoan_xu_ly")
    private TaiKhoan taiKhoanXuLy;

    @Column(name = "ly_do_tu_choi", length = 500)
    private String lyDoTuChoi;

    /** Lúc gộp, từ chối hoặc huỷ. */
    @Column(name = "ngay_xu_ly")
    private LocalDateTime ngayXuLy;

}
