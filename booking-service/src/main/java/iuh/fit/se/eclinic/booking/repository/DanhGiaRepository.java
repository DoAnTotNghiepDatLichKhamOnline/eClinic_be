package iuh.fit.se.eclinic.booking.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import iuh.fit.se.eclinic.common.entity.booking.DanhGia;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;

/**
 * Đánh giá là các cột danh_gia_* của lịch hẹn ({@link DanhGia} chỉ đọc). Gửi / sửa bằng câu UPDATE chỉ đụng các cột đó:
 * lịch hẹn không bị tăng version, không đổi ngay_cap_nhat. Kiểm duyệt và theo dõi xử lý của quản trị viên cũng vậy, và
 * không bao giờ ghi số sao, nhận xét hay ngày cập nhật đánh giá của bệnh nhân.
 */
public interface DanhGiaRepository extends Repository<DanhGia, Long> {

    Optional<DanhGia> findByLichHenId(Long lichHenId);

    /** Ghi đánh giá cho lịch hẹn chưa có đánh giá; trả 0 nếu lịch hẹn đã được đánh giá. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update lich_hen
            set danh_gia_so_sao = :soSao, danh_gia_nhan_xet = :nhanXet, danh_gia_id_tai_khoan = :idTaiKhoan,
                danh_gia_ngay_tao = :bayGio, danh_gia_ngay_cap_nhat = :bayGio
            where id_lich_hen = :idLichHen and danh_gia_so_sao is null
            """, nativeQuery = true)
    int gui(Long idLichHen, int soSao, String nhanXet, Long idTaiKhoan, LocalDateTime bayGio);

    /** Thay số sao và nhận xét của đánh giá đã có. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update lich_hen
            set danh_gia_so_sao = :soSao, danh_gia_nhan_xet = :nhanXet, danh_gia_ngay_cap_nhat = :bayGio
            where id_lich_hen = :idLichHen and danh_gia_so_sao is not null
            """, nativeQuery = true)
    int sua(Long idLichHen, int soSao, String nhanXet, LocalDateTime bayGio);

    interface SoDanhGiaTheoSao {

        int getSoSao();

        long getSoLuong();
    }

    /**
     * Số đánh giá của bác sĩ theo từng mức sao, không tính đánh giá đã ẩn; mức không có đánh giá nào không có dòng.
     */
    @Query("""
            select d.soSao as soSao, count(d) as soLuong from DanhGia d
            where d.bacSi.id = :idBacSi and d.daAn = false
            group by d.soSao
            """)
    List<SoDanhGiaTheoSao> demTheoSao(Long idBacSi);

    /**
     * Đánh giá bác sĩ nhận được, không tính đánh giá đã ẩn, mới nhất trước, kèm lượt khám để lấy ngày khám.
     */
    @Query(value = """
            select d from DanhGia d
              join fetch d.lichHen l
              join fetch l.khungGio
            where d.bacSi.id = :idBacSi and d.daAn = false
            order by d.ngayTao desc, d.id desc
            """, countQuery = "select count(d) from DanhGia d where d.bacSi.id = :idBacSi and d.daAn = false")
    Page<DanhGia> timCuaBacSi(Long idBacSi, Pageable pageable);

    /**
     * Điều kiện lọc đánh giá cho quản trị viên, dùng chung cho danh sách, câu đếm và tổng quan. Alias: {@code d} đánh giá,
     * {@code l} lịch hẹn, {@code h} hồ sơ bệnh nhân, {@code b} bác sĩ. Ngày gửi đánh giá trong [tu, den); {@code mau} là
     * mẫu LIKE (MauTimKiem) tìm trong nhận xét, tên bệnh nhân, mã tra cứu. {@code daAn}: đã ẩn / đang hiển thị.
     * {@code theoDoi}: chỉ đánh giá 1-2 sao có trạng thái theo dõi này; {@code theoDoiMacDinh} = true khi {@code theoDoi}
     * là CHUA_XU_LY để tính cả trạng thái NULL. Tham số null = không lọc.
     */
    String LOC_QUAN_TRI = """
            where (:idBacSi is null or b.id = :idBacSi)
              and (:idChuyenKhoa is null or b.chuyenKhoa.id = :idChuyenKhoa)
              and (:tu is null or d.ngayTao >= :tu)
              and (:den is null or d.ngayTao < :den)
              and (:mau is null or d.nhanXet like :mau escape '!' or h.hoTen like :mau escape '!'
                   or l.maTraCuu like :mau escape '!')
              and (:daAn is null or d.daAn = :daAn)
              and (:theoDoi is null or (d.soSao <= 2 and (d.trangThaiTheoDoi = :theoDoi
                   or (:theoDoiMacDinh = true and d.trangThaiTheoDoi is null))))
            """;

    /**
     * Đánh giá cho quản trị viên theo {@link #LOC_QUAN_TRI} và các mức sao {@code cacSao}, mới nhất trước, kèm lịch hẹn,
     * khung giờ, hồ sơ bệnh nhân, bác sĩ, chuyên khoa và quản trị viên đã ẩn / theo dõi.
     */
    @Query(value = """
            select d from DanhGia d
              join fetch d.lichHen l
              join fetch l.khungGio
              join fetch l.hoSoBenhNhan h
              join fetch d.bacSi b
              join fetch b.taiKhoan
              join fetch b.chuyenKhoa
              left join fetch d.quanTriAn qa
              left join fetch qa.taiKhoan
              left join fetch d.quanTriTheoDoi qt
              left join fetch qt.taiKhoan
            """ + LOC_QUAN_TRI + " and d.soSao in :cacSao order by d.ngayTao desc, d.id desc",
            countQuery = """
            select count(d) from DanhGia d
              join d.lichHen l
              join l.hoSoBenhNhan h
              join d.bacSi b
            """ + LOC_QUAN_TRI + " and d.soSao in :cacSao")
    Page<DanhGia> timChoQuanTri(Long idBacSi, Long idChuyenKhoa, LocalDateTime tu, LocalDateTime den, String mau,
            Boolean daAn, TrangThaiTheoDoiDanhGia theoDoi, boolean theoDoiMacDinh, Collection<Integer> cacSao,
            Pageable pageable);

    interface SoDanhGiaTheoNhom {

        int getSoSao();

        boolean getDaAn();

        TrangThaiTheoDoiDanhGia getTrangThaiTheoDoi();

        long getSoLuong();
    }

    /**
     * Số đánh giá theo (mức sao, đã ẩn, trạng thái theo dõi), cùng bộ lọc với {@link #timChoQuanTri} nhưng không lọc
     * mức sao; nhóm không có đánh giá nào không có dòng.
     */
    @Query("""
            select d.soSao as soSao, d.daAn as daAn, d.trangThaiTheoDoi as trangThaiTheoDoi, count(d) as soLuong
            from DanhGia d
              join d.lichHen l
              join l.hoSoBenhNhan h
              join d.bacSi b
            """ + LOC_QUAN_TRI + " group by d.soSao, d.daAn, d.trangThaiTheoDoi")
    List<SoDanhGiaTheoNhom> demTheoNhomChoQuanTri(Long idBacSi, Long idChuyenKhoa, LocalDateTime tu,
            LocalDateTime den, String mau, Boolean daAn, TrangThaiTheoDoiDanhGia theoDoi, boolean theoDoiMacDinh);

    /**
     * Ẩn đánh giá đang hiển thị; trả 0 nếu lịch hẹn không có đánh giá hoặc đánh giá đã bị ẩn (quản trị viên khác vừa
     * ẩn).
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update lich_hen
            set danh_gia_da_an = true, danh_gia_ly_do_an = :lyDo, danh_gia_id_quan_tri_an = :idQuanTri,
                danh_gia_an_luc = :bayGio
            where id_lich_hen = :idLichHen and danh_gia_so_sao is not null and danh_gia_da_an = false
            """, nativeQuery = true)
    int an(Long idLichHen, String lyDo, Long idQuanTri, LocalDateTime bayGio);

    /** Hiện lại đánh giá đã ẩn, xoá lý do / người / lúc ẩn; trả 0 nếu đánh giá đang hiển thị. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update lich_hen
            set danh_gia_da_an = false, danh_gia_ly_do_an = null, danh_gia_id_quan_tri_an = null,
                danh_gia_an_luc = null
            where id_lich_hen = :idLichHen and danh_gia_so_sao is not null and danh_gia_da_an = true
            """, nativeQuery = true)
    int hienLai(Long idLichHen);

    /** Ghi trạng thái theo dõi và ghi chú nội bộ; trả 0 nếu lịch hẹn không có đánh giá 1-2 sao. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update lich_hen
            set danh_gia_trang_thai_theo_doi = :trangThai, danh_gia_ghi_chu_noi_bo = :ghiChu,
                danh_gia_id_quan_tri_theo_doi = :idQuanTri, danh_gia_theo_doi_luc = :bayGio
            where id_lich_hen = :idLichHen and danh_gia_so_sao <= 2
            """, nativeQuery = true)
    int capNhatTheoDoi(Long idLichHen, String trangThai, String ghiChu, Long idQuanTri, LocalDateTime bayGio);
}
