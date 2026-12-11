package iuh.fit.se.eclinic.common.entity.medical;

import java.time.LocalDateTime;

import iuh.fit.se.eclinic.common.entity.CreatableEntity;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.catalog.BacSi;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Bản nháp "Lưu tạm" của màn hình khám: 1 bản cho 1 lịch hẹn. {@code duLieu} là JSON form khám do frontend quản lý;
 * {@code phienBanNen} là phiên bản hồ sơ bệnh án lúc lưu (null khi chưa có hồ sơ bệnh án).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ban_nhap_kham")
@AttributeOverride(name = "id", column = @Column(name = "id_ban_nhap_kham"))
public class BanNhapKham extends CreatableEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_lich_hen", nullable = false, unique = true, updatable = false)
    private LichHen lichHen;

    /** Bác sĩ lưu bản nháp gần nhất. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bac_si", nullable = false)
    private BacSi bacSi;

    @Column(name = "phien_ban_nen")
    private Integer phienBanNen;

    @Column(name = "du_lieu", columnDefinition = "MEDIUMTEXT", nullable = false)
    private String duLieu;

    /** Gán mỗi lần lưu, kể cả khi nội dung không đổi. */
    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime ngayCapNhat;

}
