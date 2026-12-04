package iuh.fit.se.eclinic.booking.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import iuh.fit.se.eclinic.common.entity.booking.NguoiThanDaLuu;

public interface NguoiThanDaLuuRepository extends JpaRepository<NguoiThanDaLuu, Long> {

    /** Người thân đã lưu của tài khoản, người vừa đặt lịch gần nhất đứng trước. */
    List<NguoiThanDaLuu> findByTaiKhoanIdOrderByLanDungCuoiDescIdDesc(Long taiKhoanId);

    Optional<NguoiThanDaLuu> findByTaiKhoanIdAndHoSoBenhNhanId(Long taiKhoanId, Long hoSoBenhNhanId);

    /** Dòng của đúng tài khoản này; dòng của tài khoản khác coi như không có. */
    Optional<NguoiThanDaLuu> findByIdAndTaiKhoanId(Long id, Long taiKhoanId);

    /**
     * Id các người thân đã lưu của tài khoản mà lịch hẹn tài khoản này đặt gần nhất (id lớn nhất) cho họ có khai BHYT,
     * để điền sẵn form đặt lịch. 1 câu truy vấn cho cả danh sách.
     */
    @Query("""
            select n.id from NguoiThanDaLuu n
            where n.taiKhoan.id = :idTaiKhoan
              and n.hoSoBenhNhan.id in (
                select l.hoSoBenhNhan.id from LichHen l
                where l.coBaoHiemYTe = true
                  and l.id in (
                    select max(l2.id) from LichHen l2
                    where l2.taiKhoanDat.id = :idTaiKhoan
                    group by l2.hoSoBenhNhan.id))
            """)
    List<Long> timIdKhaiBaoHiemYTeGanNhat(Long idTaiKhoan);

}
