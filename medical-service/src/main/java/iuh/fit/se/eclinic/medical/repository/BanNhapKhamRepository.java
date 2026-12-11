package iuh.fit.se.eclinic.medical.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import iuh.fit.se.eclinic.common.entity.medical.BanNhapKham;

public interface BanNhapKhamRepository extends JpaRepository<BanNhapKham, Long> {

    Optional<BanNhapKham> findByLichHenId(Long lichHenId);

    /**
     * Xoá bản nháp của 1 lịch hẹn (nếu có); trả số dòng đã xoá. Không clear persistence context: ghiNhan / sua còn dùng
     * lịch hẹn, hồ sơ bệnh án đang quản lý sau câu này.
     */
    @Modifying
    @Query("delete from BanNhapKham b where b.lichHen.id = :idLichHen")
    int xoaTheoLichHen(Long idLichHen);

}
