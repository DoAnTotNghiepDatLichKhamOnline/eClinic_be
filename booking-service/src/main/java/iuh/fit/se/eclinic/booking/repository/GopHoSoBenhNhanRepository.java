package iuh.fit.se.eclinic.booking.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import iuh.fit.se.eclinic.common.entity.booking.GopHoSoBenhNhan;
import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;
import iuh.fit.se.eclinic.common.enums.TrangThaiGopHoSo;
import jakarta.persistence.LockModeType;

/**
 * Gộp hồ sơ bệnh nhân trùng CCCD (bảng gop_ho_so_benh_nhan) và các câu native chuyển dữ liệu của hồ sơ bị gộp
 * ({@code biGop}) sang hồ sơ giữ ({@code giu}). Các câu chuyển dữ liệu không xoá persistence context (bên gọi còn thay
 * đổi chưa flush), trừ {@link #xoaHoSo}: chạy cuối cùng, sau đó bên gọi phải đọc lại mọi entity.
 */
public interface GopHoSoBenhNhanRepository extends JpaRepository<GopHoSoBenhNhan, Long> {

    /** Hồ sơ có yêu cầu gộp ở trạng thái này không (cổng hoàn thành khám, màn hình bác sĩ). */
    boolean existsByIdHoSoBiGopAndTrangThai(Long idHoSoBiGop, TrangThaiGopHoSo trangThai);

    /**
     * Hồ sơ có yêu cầu gộp ở trạng thái này do bác sĩ / quản trị viên nhập số CCCD (cổng hoàn thành khám, màn hình bác sĩ).
     * Yêu cầu bệnh nhân tự nhập (TAI_KHOAN) không tính: số tự khai chưa được kiểm chứng.
     */
    default boolean coYeuCauCuaNhanVien(Long idHoSoBiGop, TrangThaiGopHoSo trangThai) {
        return existsByIdHoSoBiGopAndTrangThaiAndLoaiNguoiYeuCauNot(idHoSoBiGop, trangThai, LoaiNguoiThucHien.TAI_KHOAN);
    }

    boolean existsByIdHoSoBiGopAndTrangThaiAndLoaiNguoiYeuCauNot(Long idHoSoBiGop, TrangThaiGopHoSo trangThai,
            LoaiNguoiThucHien loaiNguoiYeuCau);

    /** Yêu cầu của đúng cặp hồ sơ này ở trạng thái này (nếu có). */
    Optional<GopHoSoBenhNhan> findFirstByHoSoGiuIdAndIdHoSoBiGopAndTrangThai(Long idHoSoGiu, Long idHoSoBiGop,
            TrangThaiGopHoSo trangThai);

    /** Yêu cầu đang chờ của hồ sơ bị gộp này, mới nhất trước (hồ sơ của tôi hiện số CCCD đang chờ). */
    Optional<GopHoSoBenhNhan> findFirstByIdHoSoBiGopAndTrangThaiOrderByIdDesc(Long idHoSoBiGop, TrangThaiGopHoSo trangThai);

    /** Đã có yêu cầu cho đúng cặp hồ sơ này chưa: lưu lại cùng số CCCD không thêm dòng thứ 2. */
    boolean existsByHoSoGiuIdAndIdHoSoBiGopAndTrangThai(Long idHoSoGiu, Long idHoSoBiGop,
            TrangThaiGopHoSo trangThai);

    /** Khoá dòng yêu cầu khi quản trị viên duyệt / từ chối: 2 thao tác cùng lúc chạy lần lượt. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from GopHoSoBenhNhan g where g.id = :id")
    Optional<GopHoSoBenhNhan> findByIdForUpdate(Long id);

    /** Hàng chờ của quản trị viên, cũ nhất trước, kèm hồ sơ giữ, tài khoản của nó và người yêu cầu. */
    @Query(value = """
            select g from GopHoSoBenhNhan g
            join fetch g.hoSoGiu h left join fetch h.taiKhoan
            join fetch g.taiKhoanYeuCau
            where g.trangThai = :trangThai
            order by g.ngayTao asc, g.id asc
            """, countQuery = "select count(g) from GopHoSoBenhNhan g where g.trangThai = :trangThai")
    Page<GopHoSoBenhNhan> timTheoTrangThai(TrangThaiGopHoSo trangThai, Pageable pageable);

    /** Bí danh: lần gộp đã xong có mã người bệnh cũ này (đã viết hoa), kèm hồ sơ giữ. */
    @Query("""
            select g from GopHoSoBenhNhan g join fetch g.hoSoGiu
            where g.maNguoiBenhBiGop = :ma
              and g.trangThai = iuh.fit.se.eclinic.common.enums.TrangThaiGopHoSo.DA_GOP
            """)
    Optional<GopHoSoBenhNhan> timBiDanhTheoMaNguoiBenh(String ma);

    /** Bí danh: lần gộp đã xong có token QR cũ này, kèm hồ sơ giữ; nơi gọi so lại token bằng {@code equals}. */
    @Query("""
            select g from GopHoSoBenhNhan g join fetch g.hoSoGiu
            where g.maTokenNguoiBenhBiGop = :ma
              and g.trangThai = iuh.fit.se.eclinic.common.enums.TrangThaiGopHoSo.DA_GOP
            """)
    Optional<GopHoSoBenhNhan> timBiDanhTheoToken(String ma);

    /** SĐT có ở cả 2 hồ sơ: dòng của hồ sơ giữ nhận lần dùng cuối muộn hơn. */
    @Modifying
    @Query(value = """
            update so_dien_thoai_ho_so g
            join so_dien_thoai_ho_so b on b.so_dien_thoai = g.so_dien_thoai and b.id_ho_so_benh_nhan = :biGop
            set g.lan_dung_cuoi = greatest(g.lan_dung_cuoi, b.lan_dung_cuoi)
            where g.id_ho_so_benh_nhan = :giu
            """, nativeQuery = true)
    int gopSoDienThoaiTrung(Long giu, Long biGop);

    /** Xoá dòng SĐT của hồ sơ bị gộp mà hồ sơ giữ đã có (UNIQUE so_dien_thoai + hồ sơ). */
    @Modifying
    @Query(value = """
            delete b from so_dien_thoai_ho_so b
            join so_dien_thoai_ho_so g on g.so_dien_thoai = b.so_dien_thoai and g.id_ho_so_benh_nhan = :giu
            where b.id_ho_so_benh_nhan = :biGop
            """, nativeQuery = true)
    int xoaSoDienThoaiTrung(Long giu, Long biGop);

    @Modifying
    @Query(value = "update so_dien_thoai_ho_so set id_ho_so_benh_nhan = :giu where id_ho_so_benh_nhan = :biGop",
            nativeQuery = true)
    int chuyenSoDienThoai(Long giu, Long biGop);

    /** Xoá dòng người thân đã lưu của hồ sơ bị gộp khi cùng tài khoản đã lưu hồ sơ giữ (UNIQUE tài khoản + hồ sơ). */
    @Modifying
    @Query(value = """
            delete b from nguoi_than_da_luu b
            join nguoi_than_da_luu g on g.id_tai_khoan = b.id_tai_khoan and g.id_ho_so_benh_nhan = :giu
            where b.id_ho_so_benh_nhan = :biGop
            """, nativeQuery = true)
    int xoaNguoiThanTrung(Long giu, Long biGop);

    /** Hồ sơ giữ là của chính tài khoản này thì không còn là "người thân đã lưu" của nó. */
    @Modifying
    @Query(value = """
            delete from nguoi_than_da_luu
            where id_tai_khoan = :idTaiKhoan and id_ho_so_benh_nhan in (:giu, :biGop)
            """, nativeQuery = true)
    int xoaNguoiThanCuaChinhTaiKhoan(Long idTaiKhoan, Long giu, Long biGop);

    @Modifying
    @Query(value = "update nguoi_than_da_luu set id_ho_so_benh_nhan = :giu where id_ho_so_benh_nhan = :biGop",
            nativeQuery = true)
    int chuyenNguoiThan(Long giu, Long biGop);

    @Modifying
    @Query(value = "update lich_hen set id_ho_so_benh_nhan = :giu where id_ho_so_benh_nhan = :biGop",
            nativeQuery = true)
    int chuyenLichHen(Long giu, Long biGop);

    @Modifying
    @Query(value = "update ho_so_benh_an set id_ho_so_benh_nhan = :giu where id_ho_so_benh_nhan = :biGop",
            nativeQuery = true)
    int chuyenHoSoBenhAn(Long giu, Long biGop);

    /** Nối mảng JSON các lần từ chối liên kết của hồ sơ bị gộp vào hồ sơ giữ. */
    @Modifying
    @Query(value = """
            update ho_so_benh_nhan g
            join ho_so_benh_nhan b on b.id_ho_so_benh_nhan = :biGop
            set g.tu_choi_lien_ket = if(b.tu_choi_lien_ket is null, g.tu_choi_lien_ket,
                    json_merge_preserve(coalesce(g.tu_choi_lien_ket, json_array()), b.tu_choi_lien_ket))
            where g.id_ho_so_benh_nhan = :giu
            """, nativeQuery = true)
    int gopTuChoiLienKet(Long giu, Long biGop);

    /** Hồ sơ bị gộp vào nơi khác: các yêu cầu gộp khác đang chờ của nó thành DA_HUY. */
    @Modifying
    @Query(value = """
            update gop_ho_so_benh_nhan set trang_thai = 'DA_HUY', ngay_xu_ly = :luc
            where id_ho_so_bi_gop = :biGop and trang_thai = 'CHO_DUYET' and id_gop_ho_so <> :idTru
            """, nativeQuery = true)
    int huyYeuCauCuaHoSo(Long biGop, Long idTru, LocalDateTime luc);

    /** Xoá hồ sơ bị gộp (đã chuyển hết dữ liệu); xoá persistence context, bên gọi đọc lại mọi entity. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "delete from ho_so_benh_nhan where id_ho_so_benh_nhan = :biGop", nativeQuery = true)
    int xoaHoSo(Long biGop);

}
