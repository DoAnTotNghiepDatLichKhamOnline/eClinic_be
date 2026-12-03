package iuh.fit.se.eclinic.common.util;

import java.security.SecureRandom;
import java.util.regex.Pattern;

/**
 * Mã người bệnh: mã cố định, duy nhất của 1 hồ sơ bệnh nhân, dạng {@code BN} + 8 ký tự (vd {@code BN7KQ4M9XA}), viết hoa,
 * không dấu phân cách. Ngẫu nhiên chứ không tuần tự: mã mở được trang tóm tắt hồ sơ công khai nên không được dò ra.
 */
public final class MaNguoiBenh {

    /** 32 ký tự, bỏ 0/1/I/O cho khỏi đọc nhầm; migration V49 sinh mã cho hồ sơ có sẵn bằng đúng bảng chữ này. */
    public static final String BANG_CHU = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    public static final String TIEN_TO = "BN";
    /**
     * Dạng mã người bệnh: {@code BN} + 8 ký tự của {@link #BANG_CHU} (2-9, A-Z bỏ I và O), không phân biệt hoa thường.
     * Dùng với {@code matcher(...).matches()}; người gọi tự viết hoa trước khi tra DB.
     */
    public static final Pattern DANG = Pattern.compile("(?i)BN[2-9A-HJ-NP-Z]{8}");
    private static final int SO_KY_TU = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private MaNguoiBenh() {
    }

    /** 40 bit ngẫu nhiên; trùng (rất hiếm) thì vi phạm UNIQUE uk_ho_so_benh_nhan_ma_nguoi_benh -> 409. */
    public static String ngauNhien() {
        StringBuilder ma = new StringBuilder(TIEN_TO.length() + SO_KY_TU).append(TIEN_TO);
        for (int i = 0; i < SO_KY_TU; i++) {
            ma.append(BANG_CHU.charAt(RANDOM.nextInt(BANG_CHU.length())));
        }
        return ma.toString();
    }

}
