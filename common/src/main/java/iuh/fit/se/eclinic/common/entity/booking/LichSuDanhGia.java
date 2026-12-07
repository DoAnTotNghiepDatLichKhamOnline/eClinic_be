package iuh.fit.se.eclinic.common.entity.booking;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import iuh.fit.se.eclinic.common.entity.LichSuThayDoi;
import iuh.fit.se.eclinic.common.entity.identity.QuanTriVien;
import iuh.fit.se.eclinic.common.enums.HanhDongDanhGia;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 1 thao tác của quản trị viên trên 1 {@link DanhGia}: ẩn, hiện lại hoặc cập nhật theo dõi xử lý.
 * <ul>
 * <li>AN / HIEN_LAI: {@code lyDo} là lý do quản trị viên nhập (bắt buộc).</li>
 * <li>THEO_DOI: {@code giaTriTruoc} / {@code giaTriSau} là trạng thái theo dõi trước / sau, {@code lyDo} là ghi chú nội
 * bộ như đã lưu (có thể null).</li>
 * </ul>
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@DiscriminatorValue("DANH_GIA")
public class LichSuDanhGia extends LichSuThayDoi {

    /** Lịch hẹn mang đánh giá. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_lich_hen", updatable = false)
    private LichHen lichHen;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "hanh_dong", updatable = false, length = 20)
    private HanhDongDanhGia hanhDong;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_quan_tri_vien", updatable = false)
    private QuanTriVien quanTri;

    @Column(name = "gia_tri_truoc", updatable = false, columnDefinition = "TEXT")
    private String giaTriTruoc;

    @Column(name = "gia_tri_sau", updatable = false, columnDefinition = "TEXT")
    private String giaTriSau;

}
