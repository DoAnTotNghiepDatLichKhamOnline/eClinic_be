package iuh.fit.se.eclinic.booking.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import iuh.fit.se.eclinic.common.entity.booking.LichSuDanhGia;

/** Lịch sử kiểm duyệt và theo dõi xử lý đánh giá (lich_su_thay_doi, loai = DANH_GIA). */
public interface LichSuDanhGiaRepository extends Repository<LichSuDanhGia, Long> {

    LichSuDanhGia save(LichSuDanhGia lichSu);

    /** Các thao tác trên đánh giá của 1 lịch hẹn, mới nhất trước; lấy sẵn quản trị viên và tài khoản. */
    @Query("""
            select l from LichSuDanhGia l
              join fetch l.quanTri q
              join fetch q.taiKhoan
            where l.lichHen.id = :idLichHen
            order by l.ngayTao desc, l.id desc
            """)
    List<LichSuDanhGia> timTheoLichHen(Long idLichHen);
}
