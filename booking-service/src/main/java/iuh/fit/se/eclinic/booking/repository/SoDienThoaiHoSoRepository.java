package iuh.fit.se.eclinic.booking.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import iuh.fit.se.eclinic.common.entity.booking.SoDienThoaiHoSo;

/** Các SĐT đã dùng cho hồ sơ bệnh nhân (bảng so_dien_thoai_ho_so); chỉ ghi bằng câu upsert dưới đây. */
public interface SoDienThoaiHoSoRepository extends Repository<SoDienThoaiHoSo, Long> {

    /**
     * Thêm SĐT vào hồ sơ, đã có thì chỉ dời lần dùng cuối lên. 1 câu upsert nên 2 lần đặt cùng lúc không tạo 2 dòng (UNIQUE
     * so_dien_thoai + hồ sơ). Không xoá persistence context: lần đặt lịch đang chạy còn thay đổi chưa flush.
     */
    @Modifying
    @Query(value = """
            insert into so_dien_thoai_ho_so (id_ho_so_benh_nhan, so_dien_thoai, lan_dung_cuoi, ngay_tao)
            values (:idHoSoBenhNhan, :soDienThoai, :luc, :luc) as moi
            on duplicate key update lan_dung_cuoi = greatest(so_dien_thoai_ho_so.lan_dung_cuoi, moi.lan_dung_cuoi)
            """, nativeQuery = true)
    int ghiNhan(Long idHoSoBenhNhan, String soDienThoai, LocalDateTime luc);

    /**
     * Khoá SĐT cho lần đặt lịch đang chạy (bảng khoa_so_dien_thoai, V50): câu upsert giữ khoá ghi trên dòng của SĐT tới khi
     * commit, nên các lần đặt có chung SĐT chạy lần lượt (tra / tạo hồ sơ, đếm giới hạn theo SĐT). Gọi sau khi khoá lượt
     * khám, theo thứ tự SĐT tăng dần. Không xoá persistence context: lần đặt đang chạy còn thay đổi chưa flush.
     */
    @Modifying
    @Query(value = """
            insert into khoa_so_dien_thoai (so_dien_thoai, lan_khoa_cuoi)
            values (:soDienThoai, :luc) as moi
            on duplicate key update lan_khoa_cuoi = moi.lan_khoa_cuoi
            """, nativeQuery = true)
    int khoaSoDienThoai(String soDienThoai, LocalDateTime luc);

    /** Tài khoản đã qua lượt đối chiếu SĐT (bảng doi_chieu_so_dien_thoai_tai_khoan, V52) chưa. */
    default boolean daDoiChieu(Long idTaiKhoan) {
        return demDoiChieu(idTaiKhoan) > 0;
    }

    @Query(value = "select count(*) from doi_chieu_so_dien_thoai_tai_khoan where id_tai_khoan = :idTaiKhoan",
            nativeQuery = true)
    long demDoiChieu(Long idTaiKhoan);

    /**
     * Đánh dấu tài khoản đã qua lượt đối chiếu SĐT (upsert, chạy 1 lần cho mỗi tài khoản). Không xoá persistence context:
     * lượt đối chiếu đang chạy còn thay đổi chưa flush.
     */
    @Modifying
    @Query(value = """
            insert into doi_chieu_so_dien_thoai_tai_khoan (id_tai_khoan, so_dien_thoai, ngay_doi_chieu)
            values (:idTaiKhoan, :soDienThoai, :luc) as moi
            on duplicate key update so_dien_thoai = moi.so_dien_thoai, ngay_doi_chieu = moi.ngay_doi_chieu
            """, nativeQuery = true)
    int ghiDoiChieu(Long idTaiKhoan, String soDienThoai, LocalDateTime luc);

    boolean existsByHoSoBenhNhanIdAndSoDienThoai(Long idHoSoBenhNhan, String soDienThoai);

    /** Mọi SĐT (không trùng) của các hồ sơ này; gộp hồ sơ khoá đúng các SĐT này trước khi khoá hồ sơ. */
    @Query(value = """
            select distinct so_dien_thoai from so_dien_thoai_ho_so
            where id_ho_so_benh_nhan in (:idCacHoSo)
            """, nativeQuery = true)
    List<String> soDienThoaiCuaHoSo(Collection<Long> idCacHoSo);

}
