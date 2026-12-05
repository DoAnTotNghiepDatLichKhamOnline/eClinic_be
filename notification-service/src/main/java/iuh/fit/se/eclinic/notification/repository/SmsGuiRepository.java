package iuh.fit.se.eclinic.notification.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import iuh.fit.se.eclinic.common.entity.notification.SmsGui;
import iuh.fit.se.eclinic.common.enums.TrangThaiEmail;

public interface SmsGuiRepository extends JpaRepository<SmsGui, Long> {
    boolean existsByMaNguon(String maNguon);
    List<SmsGui> findByTrangThaiAndLanThuKeTiepLessThanEqualOrderByIdAsc(TrangThaiEmail status, LocalDateTime now, Limit limit);
    @Transactional @Modifying
    @Query("update SmsGui s set s.trangThai = iuh.fit.se.eclinic.common.enums.TrangThaiEmail.DA_GUI, s.ngayGui = :now, s.loiCuoi = null where s.id = :id and s.trangThai = iuh.fit.se.eclinic.common.enums.TrangThaiEmail.CHO_GUI")
    int danhDauDaGui(Long id, LocalDateTime now);
    @Transactional @Modifying
    @Query("update SmsGui s set s.soLanThu = :attempt, s.trangThai = :status, s.lanThuKeTiep = :next, s.loiCuoi = :error where s.id = :id and s.trangThai = iuh.fit.se.eclinic.common.enums.TrangThaiEmail.CHO_GUI")
    int ghiLoi(Long id, int attempt, TrangThaiEmail status, LocalDateTime next, String error);
    @Transactional @Modifying
    @Query("delete from SmsGui s where s.trangThai <> iuh.fit.se.eclinic.common.enums.TrangThaiEmail.CHO_GUI and s.ngayTao < :before")
    int xoaDaXongTruoc(LocalDateTime before);
}
