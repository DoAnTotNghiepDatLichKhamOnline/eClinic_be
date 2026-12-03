package iuh.fit.se.eclinic.common.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

/**
 * Mã lượt khám của 1 lịch hẹn đã khám xong, dạng {@code LK-<ngày khám yyyyMMdd>-<6 chữ số>}. 6 chữ số = (id lịch hẹn x
 * 382919) mod 10^6: 382919 nguyên tố cùng nhau với 10 nên đây là song ánh mod 10^6, 2 lịch hẹn chỉ trùng mã khi id cách
 * nhau bội số của 10^6 và cùng ngày khám. Không cần thử lại hay kiểm tra mã đã có khi nhiều lượt cùng hoàn thành.
 */
public final class MaLuotKham {

    /** Migration V49 sinh mã cho lịch hẹn đã hoàn thành bằng đúng công thức này. */
    private static final long HE_SO = 382_919L;
    private static final long MOD = 1_000_000L;
    /** Dạng mã lượt khám, không phân biệt hoa thường; dùng với {@code matcher(...).matches()}. */
    public static final Pattern DANG = Pattern.compile("(?i)LK-\\d{8}-\\d{6}");

    private MaLuotKham() {
    }

    /** {@code ngayKham} = ngày của khung giờ khám, như mã tra cứu. */
    public static String tu(long idLichHen, LocalDate ngayKham) {
        return "LK-%s-%06d".formatted(ngayKham.format(DateTimeFormatter.BASIC_ISO_DATE),
                Math.floorMod(idLichHen * HE_SO, MOD));
    }

}
