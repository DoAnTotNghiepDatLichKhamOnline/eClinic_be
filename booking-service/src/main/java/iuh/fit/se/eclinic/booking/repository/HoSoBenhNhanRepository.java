package iuh.fit.se.eclinic.booking.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import jakarta.persistence.LockModeType;

public interface HoSoBenhNhanRepository extends JpaRepository<HoSoBenhNhan, Long> {

    Optional<HoSoBenhNhan> findByTaiKhoanId(Long taiKhoanId);

    Optional<HoSoBenhNhan> findByCccd(String cccd);

    /** Theo mã người bệnh (đã viết hoa). */
    Optional<HoSoBenhNhan> findByMaNguoiBenh(String maNguoiBenh);

    /** Theo token QR hồ sơ; collation của cột không phân biệt hoa thường nên nơi gọi so lại bằng {@code equals}. */
    Optional<HoSoBenhNhan> findByMaTokenNguoiBenh(String maTokenNguoiBenh);

    /** Như {@link #findByCccd} nhưng khoá dòng hồ sơ (SELECT ... */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HoSoBenhNhan h where h.cccd = :cccd")
    Optional<HoSoBenhNhan> findByCccdForUpdate(String cccd);

    /**
     * Hồ sơ lúc đặt lịch: có 1 trong các SĐT (bảng so_dien_thoai_ho_so) và cùng ngày sinh (hoặc chưa có ngày sinh), id
     * tăng dần, khoá dòng. Người gọi còn lọc theo họ tên chuẩn hoá ({@code ChuanHoaTen.giongNhau}).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select h from HoSoBenhNhan h
            where (h.ngaySinh = :ngaySinh or h.ngaySinh is null)
              and exists (select 1 from SoDienThoaiHoSo s
                          where s.hoSoBenhNhan = h and s.soDienThoai in :cacSoDienThoai)
            order by h.id asc
            """)
    List<HoSoBenhNhan> timTheoSoDienThoaiVaNgaySinhForUpdate(Collection<String> cacSoDienThoai, LocalDate ngaySinh);

    /**
     * Hồ sơ chưa gắn tài khoản nào có SĐT này (bảng so_dien_thoai_ho_so), id tăng dần, khoá dòng: lượt đối chiếu SĐT lúc
     * tài khoản mới đăng nhập. Gọi sau khi đã khoá SĐT ({@code SoDienThoaiHoSoRepository.khoaSoDienThoai}).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select h from HoSoBenhNhan h
            where h.taiKhoan is null
              and exists (select 1 from SoDienThoaiHoSo s where s.hoSoBenhNhan = h and s.soDienThoai = :soDienThoai)
            order by h.id asc
            """)
    List<HoSoBenhNhan> timChuaLienKetTheoSoDienThoaiForUpdate(String soDienThoai);

    /** Khoá dòng hồ sơ khi quản trị viên duyệt / từ chối liên kết, để 2 thao tác cùng lúc chạy lần lượt. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HoSoBenhNhan h where h.id = :id")
    Optional<HoSoBenhNhan> findByIdForUpdate(Long id);

    /** Hồ sơ theo trạng thái liên kết kèm tài khoản đang gắn (hàng chờ xác minh của quản trị viên), cũ nhất trước. */
    @Query(value = "select h from HoSoBenhNhan h join fetch h.taiKhoan where h.trangThaiLienKet = :trangThai"
            + " order by h.id asc",
            countQuery = "select count(h) from HoSoBenhNhan h where h.trangThaiLienKet = :trangThai")
    Page<HoSoBenhNhan> timTheoTrangThaiLienKet(TrangThaiLienKet trangThai, Pageable pageable);

    /**
     * Danh sách hồ sơ của quản trị viên, hồ sơ mới tạo trước, kèm tài khoản đang gắn (nếu có). {@code idTheoMa}: hồ sơ
     * của mã người bệnh vừa gõ (null nếu không phải mã người bệnh).
     */
    @Query(value = """
            select h from HoSoBenhNhan h left join fetch h.taiKhoan
            where (:trangThai is null or h.trangThaiLienKet = :trangThai)
              and (:mau is null or h.hoTen like :mau escape '!' or h.soDienThoai like :mau escape '!'
                   or h.soBaoHiemYTe like :mau escape '!' or h.cccd = :cccd or h.id = :idTheoMa)
            order by h.id desc
            """, countQuery = """
            select count(h) from HoSoBenhNhan h
            where (:trangThai is null or h.trangThaiLienKet = :trangThai)
              and (:mau is null or h.hoTen like :mau escape '!' or h.soDienThoai like :mau escape '!'
                   or h.soBaoHiemYTe like :mau escape '!' or h.cccd = :cccd or h.id = :idTheoMa)
            """)
    Page<HoSoBenhNhan> timChoQuanTri(String mau, String cccd, Long idTheoMa, TrangThaiLienKet trangThai,
            Pageable pageable);

}
