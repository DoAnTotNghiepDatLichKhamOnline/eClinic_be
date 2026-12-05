package iuh.fit.se.eclinic.common.entity.notification;

import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import iuh.fit.se.eclinic.common.entity.HangChoGui;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.enums.TrangThaiEmail;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** SMS chờ gửi của notification-service (hàng SMS_GUI trong hang_cho_gui). */
@Getter @Setter @NoArgsConstructor
@Entity @DiscriminatorValue("SMS_GUI")
public class SmsGui extends HangChoGui {
    @Column(name="ma_nguon", length=64) private String maNguon;
    @Column(name="so_dien_thoai_nhan", length=20) private String soDienThoaiNhan;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(name="ngon_ngu", length=5) private NgonNgu ngonNgu;
    @Column(name="khoa_mau", length=80) private String khoaMau;
    @Column(name="tham_so", columnDefinition="TEXT") private String thamSo;
    @Column(name="id_lich_hen") private Long idLichHen;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(name="trang_thai", length=10) private TrangThaiEmail trangThai = TrangThaiEmail.CHO_GUI;
    @Column(name="so_lan_loi", nullable=false) private int soLanThu;
    @Column(name="lan_thu_ke_tiep") private LocalDateTime lanThuKeTiep;
    @Column(name="loi_cuoi", length=100) private String loiCuoi;
    @Column(name="ngay_gui") private LocalDateTime ngayGui;
}
