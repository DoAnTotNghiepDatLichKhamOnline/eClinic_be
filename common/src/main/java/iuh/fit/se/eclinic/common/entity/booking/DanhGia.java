package iuh.fit.se.eclinic.common.entity.booking;

import java.time.LocalDateTime;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.type.SqlTypes;

import iuh.fit.se.eclinic.common.entity.catalog.BacSi;
import iuh.fit.se.eclinic.common.entity.identity.QuanTriVien;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Đánh giá của bệnh nhân cho 1 lượt khám đã hoàn thành, là các cột danh_gia_* của chính lịch hẹn (mỗi lịch hẹn tối đa 1
 * đánh giá). Chỉ để đọc: gửi / sửa đánh giá bằng câu UPDATE riêng trong {@code DanhGiaRepository}, nên lịch hẹn không bị
 * tăng version hay đổi ngày cập nhật. Lịch hẹn chưa được đánh giá không phải là 1 {@code DanhGia}.
 * <p>
 * Kiểm duyệt (ẩn / hiện lại) và theo dõi xử lý của quản trị viên cũng ghi bằng câu UPDATE riêng, và không bao giờ đụng
 * tới số sao hay nhận xét của bệnh nhân. Đánh giá đã ẩn không tính vào điểm công khai và trang bác sĩ.
 */
@Getter
@NoArgsConstructor
@Entity
@Immutable
@Table(name = "lich_hen")
@SQLRestriction("danh_gia_so_sao is not null")
public class DanhGia {

    /** = id lịch hẹn. */
    @Id
    @Column(name = "id_lich_hen")
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_lich_hen")
    private LichHen lichHen;

    /** Bác sĩ của lượt khám. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bac_si", insertable = false, updatable = false)
    private BacSi bacSi;

    /** Tài khoản đã gửi đánh giá: bệnh nhân hoặc người đặt lịch. */
    @Column(name = "danh_gia_id_tai_khoan")
    private Long idTaiKhoan;

    /** 1..5. */
    @Column(name = "danh_gia_so_sao")
    private int soSao;

    @Column(name = "danh_gia_nhan_xet", length = 1000)
    private String nhanXet;

    @Column(name = "danh_gia_ngay_tao")
    private LocalDateTime ngayTao;

    @Column(name = "danh_gia_ngay_cap_nhat")
    private LocalDateTime ngayCapNhat;

    /** Quản trị viên đã ẩn đánh giá khỏi trang công khai và trang bác sĩ. */
    @Column(name = "danh_gia_da_an", nullable = false)
    private boolean daAn;

    /** Lý do ẩn; null khi đang hiển thị. */
    @Column(name = "danh_gia_ly_do_an", length = 500)
    private String lyDoAn;

    @Column(name = "danh_gia_an_luc")
    private LocalDateTime anLuc;

    /** Quản trị viên đã ẩn; null khi đang hiển thị. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "danh_gia_id_quan_tri_an")
    private QuanTriVien quanTriAn;

    /** Chỉ đánh giá 1-2 sao; null = CHUA_XU_LY. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "danh_gia_trang_thai_theo_doi", length = 20)
    private TrangThaiTheoDoiDanhGia trangThaiTheoDoi;

    /** Ghi chú nội bộ của quản trị viên; không gửi cho bệnh nhân hay bác sĩ. */
    @Column(name = "danh_gia_ghi_chu_noi_bo", length = 1000)
    private String ghiChuNoiBo;

    @Column(name = "danh_gia_theo_doi_luc")
    private LocalDateTime theoDoiLuc;

    /** Quản trị viên cập nhật theo dõi gần nhất. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "danh_gia_id_quan_tri_theo_doi")
    private QuanTriVien quanTriTheoDoi;
}
