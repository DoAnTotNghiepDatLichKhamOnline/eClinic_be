package iuh.fit.se.eclinic.chatbot.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import iuh.fit.se.eclinic.common.entity.catalog.ChuyenKhoa;
import iuh.fit.se.eclinic.common.enums.NgonNgu;

/** Chỉ dẫn hệ thống gửi cho mô hình, lấy từ {@code chatbot/loi-nhac-he-thong.txt} kèm dữ liệu hôm nay. */
@Component
public class LoiNhacHeThong {

    /** Mô hình trả đúng chuỗi này khi câu hỏi ngoài phạm vi; server thay bằng câu từ chối của mình. */
    public static final String DANH_DAU_NGOAI_PHAM_VI = "[NGOAI_PHAM_VI]";

    /** Mở đầu dòng ghi chú server gắn vào câu trả lời cũ khi gửi lại lịch sử cho mô hình. */
    public static final String GHI_CHU_DA_HIEN = "[DATA SHOWN TO THE USER WITH THIS ANSWER]";

    /**
     * Lượt "người dùng" server thêm khi câu trả lời của mô hình chỉ có dòng ghi chú, để hỏi lại 1 lần. Không chứa dấu
     * hiệu ghi chú hay dòng nào của {@link #DAU_HIEU_LO}.
     */
    public static final String NHAC_TRA_LOI = "(Automatic check, not written by the user: your last reply contained no"
            + " text for the user. Answer the user's last message now, in plain text, following the language rules. Do"
            + " not write any bracketed note line.)";

    private static final String TEP = "chatbot/loi-nhac-he-thong.txt";
    private static final String TEP_CO_CA_NHAN = "chatbot/du-lieu-ca-nhan-co.txt";
    private static final String TEP_KHONG_CA_NHAN = "chatbot/du-lieu-ca-nhan-khong.txt";
    /** Các dòng chỉ có trong chỉ dẫn: câu trả lời chứa 1 dòng là mô hình đang chép lại chỉ dẫn. */
    private static final List<String> DAU_HIEU_LO = List.of("WHAT YOU HELP WITH", "WHAT YOU KNOW ABOUT THE SITE",
            "SPECIALTIES OF THIS CLINIC", "LOOKING UP DOCTORS AND FREE TIMES", "BOOKING FOR THE USER",
            "BOOKING FROM A TICKET CODE", GHI_CHU_DA_HIEN);
    private static final int SO_CHUYEN_KHOA_TOI_DA = 40;
    private static final int DO_DAI_TOI_DA = 600;

    private final String mau;
    private final String coCaNhan;
    private final String khongCaNhan;

    public LoiNhacHeThong() {
        try {
            this.mau = new ClassPathResource(TEP).getContentAsString(StandardCharsets.UTF_8)
                    .replace("{{DANH_DAU}}", DANH_DAU_NGOAI_PHAM_VI)
                    .replace("{{GHI_CHU_DA_HIEN}}", GHI_CHU_DA_HIEN);
            this.coCaNhan = new ClassPathResource(TEP_CO_CA_NHAN).getContentAsString(StandardCharsets.UTF_8).strip();
            this.khongCaNhan = new ClassPathResource(TEP_KHONG_CA_NHAN).getContentAsString(StandardCharsets.UTF_8)
                    .strip();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public String soan(NgonNgu ngonNgu, List<ChuyenKhoa> cacChuyenKhoa, LocalDate homNay, boolean coCaNhan) {
        StringBuilder danhSach = new StringBuilder();
        for (ChuyenKhoa chuyenKhoa : cacChuyenKhoa.stream().limit(SO_CHUYEN_KHOA_TOI_DA).toList()) {
            danhSach.append("- id ").append(chuyenKhoa.getId()).append(" | ").append(motDong(chuyenKhoa.ten(ngonNgu)));
            themPhan(danhSach, "treats", chuyenKhoa.moTa(ngonNgu));
            themPhan(danhSach, "common symptoms", chuyenKhoa.trieuChung(ngonNgu));
            danhSach.append('\n');
        }
        if (danhSach.isEmpty()) {
            danhSach.append("(the clinic has not published any specialty yet)\n");
        }
        return mau.replace("{{NGON_NGU}}", ngonNgu == NgonNgu.EN ? "English" : "Vietnamese")
                .replace("{{HOM_NAY}}",
                        homNay + " (" + homNay.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + ")")
                .replace("{{DU_LIEU_CA_NHAN}}", coCaNhan ? this.coCaNhan : khongCaNhan)
                .replace("{{CHUYEN_KHOA}}", danhSach.toString().stripTrailing());
    }

    /**
     * Phần câu trả lời trước dòng ghi chú đầu tiên (mô hình đôi khi chép dòng ghi chú theo lịch sử), đã bỏ khoảng trắng
     * hai đầu; null giữ null.
     */
    public static String boGhiChu(String traLoi) {
        if (traLoi == null) {
            return null;
        }
        int viTri = traLoi.indexOf(GHI_CHU_DA_HIEN);
        return (viTri < 0 ? traLoi : traLoi.substring(0, viTri)).strip();
    }

    /** Câu trả lời có chép lại 1 phần chỉ dẫn này không. */
    public boolean biLo(String traLoi) {
        return traLoi != null && DAU_HIEU_LO.stream().anyMatch(traLoi::contains);
    }

    private static void themPhan(StringBuilder danhSach, String nhan, String noiDung) {
        if (noiDung != null && !noiDung.isBlank()) {
            danhSach.append(" | ").append(nhan).append(": ").append(motDong(noiDung));
        }
    }

    /** Chữ do quản trị viên nhập: gộp về 1 dòng và cắt bớt để 1 chuyên khoa không chiếm hết chỉ dẫn. */
    private static String motDong(String chu) {
        String gon = chu.replaceAll("\\s+", " ").strip();
        return gon.length() > DO_DAI_TOI_DA ? gon.substring(0, DO_DAI_TOI_DA) : gon;
    }

}
