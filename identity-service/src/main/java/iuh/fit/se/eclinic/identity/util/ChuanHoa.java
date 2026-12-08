package iuh.fit.se.eclinic.identity.util;

import java.util.Locale;
import java.util.regex.Pattern;

/** Chuẩn hoá dữ liệu trước khi lưu / so sánh. */
public final class ChuanHoa {

    /** SĐT di động Việt Nam đã bỏ ký tự phân cách: 0 + 9 chữ số (cùng luật với SĐT lúc đăng ký). */
    private static final Pattern DANG_SO_DIEN_THOAI = Pattern.compile("^0\\d{9}$");

    /** Khoảng trắng, dấu chấm, gạch ngang người dùng hay gõ chen giữa các số. */
    private static final Pattern KY_TU_PHAN_CACH = Pattern.compile("[\\s.\\-]");

    /** SĐT đủ 11 chữ số viết theo mã quốc gia không có dấu +: 84 + 9 chữ số. */
    private static final Pattern DAU_SO_84 = Pattern.compile("^84\\d{9}$");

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

    /**
     * Từ khoá tìm SĐT: bỏ ký tự phân cách, đầu số +84 (hoặc 84 + 9 chữ số) đổi thành 0;
     * "+84 902.000-093" -> "0902000093". Có thể trả chuỗi rỗng.
     */
    public static String soDienThoaiTimKiem(String tuKhoa) {
        String so = soDienThoai(tuKhoa);
        if (so.startsWith("+84")) {
            return "0" + so.substring(3);
        }
        if (DAU_SO_84.matcher(so).matches()) {
            return "0" + so.substring(2);
        }
        return so;
    }

    /** Tên đăng nhập có dạng SĐT (sau khi bỏ ký tự phân cách) thì tra theo SĐT, còn lại tra theo email. */
    public static boolean laSoDienThoai(String tenDangNhap) {
        return tenDangNhap != null && DANG_SO_DIEN_THOAI.matcher(soDienThoai(tenDangNhap)).matches();
    }

}
