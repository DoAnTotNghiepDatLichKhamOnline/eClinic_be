package iuh.fit.se.eclinic.identity.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.TrangThaiTaiKhoan;
import iuh.fit.se.eclinic.common.enums.VaiTro;
import iuh.fit.se.eclinic.identity.util.ChuanHoa;

public interface TaiKhoanRepository extends JpaRepository<TaiKhoan, Long> {

    Optional<TaiKhoan> findByEmail(String email);

    Optional<TaiKhoan> findBySoDienThoai(String soDienThoai);

    /** Tên đăng nhập dạng SĐT tra theo SĐT (đã bỏ ký tự phân cách), còn lại tra theo email (đã chuẩn hoá). */
    default Optional<TaiKhoan> timTheoTenDangNhap(String tenDangNhap) {
        return ChuanHoa.laSoDienThoai(tenDangNhap)
                ? findBySoDienThoai(ChuanHoa.soDienThoai(tenDangNhap))
                : findByEmail(ChuanHoa.email(tenDangNhap));
    }

    Optional<TaiKhoan> findByGoogleId(String googleId);

    boolean existsByEmail(String email);

    boolean existsBySoDienThoai(String soDienThoai);

    boolean existsBySoDienThoaiAndIdNot(String soDienThoai, Long id);

    boolean existsByVaiTro(VaiTro vaiTro);

    /** Ký tự thoát của {@code mau} trong {@link #timKiem}. */
    char KY_TU_THOAT = '!';

    /**
     * Danh sách tài khoản cho quản trị viên; tham số null là không lọc theo tiêu chí đó.
     * Cột ho_ten dùng utf8mb4_unicode_ci, nơi Đ là chữ riêng (khác D); so khớp họ tên qua
     * utf8mb4_0900_ai_ci để "duc" tìm được "Đức". {@code mauSdt} là {@code mau} dựng từ từ khoá đã chuẩn hoá
     * theo kiểu SĐT (bỏ ký tự phân cách, +84 -> 0); null khi {@code mau} null.
     */
    @Query("select t from TaiKhoan t where (:vaiTro is null or t.vaiTro = :vaiTro)"
            + " and (:trangThai is null or t.trangThai = :trangThai)"
            + " and (:mau is null or collate(t.hoTen as utf8mb4_0900_ai_ci) like :mau escape '!'"
            + " or t.email like :mau escape '!' or t.soDienThoai like :mauSdt escape '!')")
    Page<TaiKhoan> timKiem(String mau, String mauSdt, VaiTro vaiTro, TrangThaiTaiKhoan trangThai, Pageable pageable);

}
