package iuh.fit.se.eclinic.common.entity.booking;

import java.time.LocalDateTime;

import iuh.fit.se.eclinic.common.entity.CreatableEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 1 SĐT đã dùng cho 1 hồ sơ bệnh nhân (SĐT người khám nhập lúc đặt lịch, SĐT liên hệ / người giám hộ, SĐT sửa trong hồ
 * sơ). 1 hồ sơ có nhiều SĐT, 1 SĐT dùng chung cho nhiều hồ sơ (cả gia đình). Lúc chạy chỉ ghi bằng câu upsert của
 * booking-service (SoDienThoaiHoSoRepository.ghiNhan); entity này để validate schema và cho dữ liệu mẫu.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "so_dien_thoai_ho_so", uniqueConstraints = @UniqueConstraint(name = "uk_so_dien_thoai_ho_so",
        columnNames = { "so_dien_thoai", "id_ho_so_benh_nhan" }))
@AttributeOverride(name = "id", column = @Column(name = "id_so_dien_thoai_ho_so"))
public class SoDienThoaiHoSo extends CreatableEntity {

    // Chỉ gộp hồ sơ (GopHoSoBenhNhanServiceImpl) đổi cột này, bằng câu native.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ho_so_benh_nhan", nullable = false, updatable = false)
    private HoSoBenhNhan hoSoBenhNhan;

    @Column(name = "so_dien_thoai", nullable = false, length = 20)
    private String soDienThoai;

    /** Lần gần nhất SĐT này được dùng cho hồ sơ (đặt lịch, sửa hồ sơ). */
    @Column(name = "lan_dung_cuoi", nullable = false)
    private LocalDateTime lanDungCuoi;

    public static SoDienThoaiHoSo tao(HoSoBenhNhan hoSoBenhNhan, String soDienThoai, LocalDateTime luc) {
        SoDienThoaiHoSo dong = new SoDienThoaiHoSo();
        dong.setHoSoBenhNhan(hoSoBenhNhan);
        dong.setSoDienThoai(soDienThoai);
        dong.setLanDungCuoi(luc);
        return dong;
    }

}
