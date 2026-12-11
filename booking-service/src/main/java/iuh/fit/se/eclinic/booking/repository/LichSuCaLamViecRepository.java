package iuh.fit.se.eclinic.booking.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import iuh.fit.se.eclinic.common.entity.scheduling.LichSuCaLamViec;

/** Lịch sử thay đổi ca làm việc. */
public interface LichSuCaLamViecRepository extends Repository<LichSuCaLamViec, Long> {

    LichSuCaLamViec save(LichSuCaLamViec lichSu);

    /** Mọi dòng lịch sử của 1 ca, cũ nhất trước; lấy sẵn quản trị viên, bác sĩ, phòng khám. */
    @Query("""
            select l from LichSuCaLamViec l
              join fetch l.quanTri q
              join fetch q.taiKhoan
              join fetch l.bacSi b
              join fetch b.taiKhoan
              join fetch l.phongKham
            where l.lichLamViec.id = :idLichLamViec
            order by l.ngayTao, l.id
            """)
    List<LichSuCaLamViec> timTheoCa(Long idLichLamViec);

    /** Dòng lịch sử mới nhất của 1 ca (id lớn nhất). */
    @Query("""
            select s from LichSuCaLamViec s
            where s.lichLamViec.id = :idLichLamViec
              and s.id = (select max(s2.id) from LichSuCaLamViec s2 where s2.lichLamViec.id = :idLichLamViec)
            """)
    Optional<LichSuCaLamViec> timDongMoiNhatCuaCa(Long idLichLamViec);

    /** 1 ca đã hủy chờ khôi phục: id ca, bác sĩ, và quản trị viên (id hồ sơ) đã cho bác sĩ ngừng công tác. */
    interface CaChoKhoiPhuc {

        Long getIdLichLamViec();

        Long getIdBacSi();

        Long getIdQuanTriVien();
    }

    /**
     * Ca đã hủy vì bác sĩ ngừng công tác, nay bác sĩ đã công tác lại: ca DA_HUY chưa kết thúc (ca đang diễn ra hôm nay
     * vẫn tính), bác sĩ DANG_CONG_TAC với tài khoản DA_KICH_HOAT, và dòng lịch sử mới nhất của ca là HUY do
     * NGUNG_CONG_TAC. Ca đã khôi phục thành HOAT_DONG nên chạy lại không thấy nữa.
     *
     * @param idBacSi null: mọi bác sĩ
     */
    @Query("""
            select l.id as idLichLamViec, b.id as idBacSi, s.quanTri.id as idQuanTriVien
            from LichSuCaLamViec s
              join s.lichLamViec l
              join l.bacSi b
              join b.taiKhoan t
            where l.trangThai = iuh.fit.se.eclinic.common.enums.TrangThaiLichLamViec.DA_HUY
              and (l.ngayLamViec > :homNay or (l.ngayLamViec = :homNay and l.gioKetThuc > :gioHienTai))
              and b.trangThai = iuh.fit.se.eclinic.common.enums.TrangThaiBacSi.DANG_CONG_TAC
              and t.trangThai = iuh.fit.se.eclinic.common.enums.TrangThaiTaiKhoan.DA_KICH_HOAT
              and (:idBacSi is null or b.id = :idBacSi)
              and s.hanhDong = iuh.fit.se.eclinic.common.enums.HanhDongCa.HUY
              and s.nguon = iuh.fit.se.eclinic.common.enums.NguonThayDoiCa.NGUNG_CONG_TAC
              and s.id = (select max(s2.id) from LichSuCaLamViec s2 where s2.lichLamViec = l)
            order by b.id, l.ngayLamViec, l.gioBatDau
            """)
    List<CaChoKhoiPhuc> timCaChoKhoiPhuc(Long idBacSi, LocalDate homNay, LocalTime gioHienTai);

}
