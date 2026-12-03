package iuh.fit.se.eclinic.identity.util;

import java.util.Locale;
import java.util.regex.Pattern;

/** Chuẩn hoá dữ liệu trước khi lưu / so sánh. */
public final class ChuanHoa {

    /** SĐT di động Việt Nam đã bỏ ký tự phân cách: 0 + 9 chữ số (cùng luật với SĐT lúc đăng ký). */
    private static final Pattern DANG_SO_DIEN_THOAI = Pattern.compile("^0\\d{9}$");

    /** Khoảng trắng, dấu chấm, gạch ngang người dùng hay gõ chen giữa các số. */
    private static final Pattern KY_TU_PHAN_CACH = Pattern.compile("[\\s.\\-]");

    private ChuanHoa() {
    }

    /** Bỏ khoảng trắng 2 đầu, chữ thường. */
    public static String email(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Bỏ khoảng trắng, dấu chấm và gạch ngang: "090 123.45-67" -> "0901234567". */
    public static String soDienThoai(String soDienThoai) {
        return KY_TU_PHAN_CACH.matcher(soDienThoai).replaceAll("");
    }

    /** Tên đăng nhập có dạng SĐT (sau khi bỏ ký tự phân cách) thì tra theo SĐT, còn lại tra theo email. */
    public static boolean laSoDienThoai(String tenDangNhap) {
        return tenDangNhap != null && DANG_SO_DIEN_THOAI.matcher(soDienThoai(tenDangNhap)).matches();
    }

}
