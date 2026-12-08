package iuh.fit.se.eclinic.common.testsupport;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import iuh.fit.se.eclinic.common.enums.VaiTro;
import iuh.fit.se.eclinic.common.security.JwtConfig;

/** Giả lập người dùng đã đăng nhập trong test MockMvc: {@code .with(NguoiDungGiaLap.bacSi(5L))}. */
public final class NguoiDungGiaLap {

    private NguoiDungGiaLap() {
    }

    public static RequestPostProcessor bacSi(Long idTaiKhoan) {
        return giaLap(idTaiKhoan, VaiTro.BAC_SI);
    }

    public static RequestPostProcessor benhNhan(Long idTaiKhoan) {
        return giaLap(idTaiKhoan, VaiTro.BENH_NHAN);
    }

    public static RequestPostProcessor quanTriVien(Long idTaiKhoan) {
        return giaLap(idTaiKhoan, VaiTro.QUAN_TRI_VIEN);
    }

    /** Bệnh nhân có token gắn với phiên đăng nhập {@code maPhien} (claim "phien"), như token thật sau khi đăng nhập. */
    public static RequestPostProcessor benhNhan(Long idTaiKhoan, String maPhien) {
        return giaLap(idTaiKhoan, VaiTro.BENH_NHAN, maPhien);
    }

    private static RequestPostProcessor giaLap(Long idTaiKhoan, VaiTro vaiTro) {
        return giaLap(idTaiKhoan, vaiTro, null);
    }

    private static RequestPostProcessor giaLap(Long idTaiKhoan, VaiTro vaiTro, String maPhien) {
        return jwt()
                .jwt(token -> {
                    token.subject(String.valueOf(idTaiKhoan)).claim(JwtConfig.CLAIM_VAI_TRO, vaiTro.name());
                    if (maPhien != null) {
                        token.claim(JwtConfig.CLAIM_PHIEN, maPhien);
                    }
                })
                .authorities(new SimpleGrantedAuthority("ROLE_" + vaiTro.name()));
    }

}
