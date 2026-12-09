package iuh.fit.se.eclinic.chatbot.service;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.BanThan;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.BenhNhanDat;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.ChiTietLichHen;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.DatLichBiTuChoi;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.DatLichBody;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.DatLichDaDat;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.KhongRoKetQuaDatLich;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.LichHenCuaToi;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.NguoiGiamHoDat;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.NguoiGiamHoLuu;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.NguoiThan;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.ThongTinDatLich;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.CaKham;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.KhongTraCuuDuoc;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.KhungGio;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.NgayConCho;
import lombok.RequiredArgsConstructor;

/**
 * Chọn khung giờ còn trống và đặt lịch hộ người đang chat, qua API có sẵn của booking-service. Tách khỏi phần nối với mô
 * hình ({@link TraCuuPhongKham}) để đặt lịch tái khám, đặt lại lịch dùng chung.
 */
@Component
@RequiredArgsConstructor
public class DatLichHo {

    /** Số khung thử đặt: khung đầu bị người khác lấy mất thì thử thêm 1 khung. */
    private static final int SO_KHUNG_THU_TOI_DA = 2;
    private static final DateTimeFormatter GIO_GUI_DI = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final DateTimeFormatter NGAY_TRONG_MA = DateTimeFormatter.BASIC_ISO_DATE;
    /** Mã tra cứu ECL-yyyyMMdd-số; nhóm 1 là ngày khám. */
    public static final Pattern MA_TRA_CUU = Pattern.compile("ECL-(\\d{8})-\\d+", Pattern.CASE_INSENSITIVE);
    /** Số ngày còn chỗ xét khi đề xuất đặt lại lịch. */
    private static final int SO_NGAY_DE_XUAT_TOI_DA = 3;

    private final DuLieuPhongKhamClient phongKhamClient;
    private final DuLieuCuaToiClient cuaToiClient;

    /**
     * 1 khung giờ còn chỗ; {@code idLichLamViec} null = bác sĩ bất kỳ (phòng khám xếp bác sĩ). Giờ dạng ISO. Phòng, tầng
     * chỉ có khi khung thuộc 1 ca của 1 bác sĩ.
     */
    public record KhungTrong(Long idLichLamViec, String gioBatDau, String gioKetThuc, String tenPhong, String tang) {
    }

    /**
     * Những gì cần để đặt 1 lịch: bác sĩ ({@code idBacSi}) hoặc chuyên khoa, ngày, giờ mong muốn (null = sớm nhất).
     *
     * @param dungGio chỉ đặt khung bắt đầu đúng {@code gioMongMuon} (giờ đã đề xuất và người dùng đã đồng ý), không thử
     *                khung khác
     */
    public record YeuCauDat(Long idChuyenKhoa, Long idBacSi, LocalDate ngay, LocalTime gioMongMuon,
            BenhNhanDat benhNhan, NguoiGiamHoDat nguoiGiamHo, boolean datChoBanThan, String lyDoKham,
            boolean dungGio) {
    }

    /** Người khám của lịch mới theo lịch cũ, hoặc lý do chưa đặt được ({@code khongDat} khác null). */
    public record KetQuaNguoiKham(BenhNhanDat benhNhan, NguoiGiamHoDat nguoiGiamHo, boolean datChoBanThan,
            KhongDat khongDat) {

        static KetQuaNguoiKham khong(LyDoKhongDat lyDo) {
            return new KetQuaNguoiKham(null, null, false, KhongDat.chi(lyDo));
        }
    }

    /** Ngày trống gần nhất của 1 bác sĩ và khung trống sớm nhất của ngày đó. Chỉ là đề xuất, chưa đặt gì. */
    public record DeXuat(String ngay, KhungTrong khung) {
    }

    public enum LyDoKhongDat {
        HET_CHO, VUOT_GIOI_HAN, TRUNG_GIO, CAN_NGUOI_GIAM_HO, HO_SO_CHUA_SAN_SANG, QUA_NHIEU_LAN, KHONG_RO_KET_QUA,
        KHONG_KHA_DUNG, KHAC
    }

    public sealed interface KetQuaDat permits DaDat, KhongDat {
    }

    public record DaDat(DatLichDaDat lich) implements KetQuaDat {
    }

    /**
     * @param thongDiep          câu thông báo của booking-service (theo ngôn ngữ request), null khi không có
     * @param ngayConChoGanNhat  ngày gần nhất sau ngày xin đặt còn chỗ, chỉ có khi {@link LyDoKhongDat#HET_CHO}
     */
    public record KhongDat(LyDoKhongDat lyDo, String thongDiep, String ngayConChoGanNhat) implements KetQuaDat {

        static KhongDat chi(LyDoKhongDat lyDo) {
            return new KhongDat(lyDo, null, null);
        }
    }

    /** Bệnh nhân là chính tài khoản, hoặc lý do chưa đặt được cho bản thân. */
    public record KetQuaBanThan(BenhNhanDat benhNhan, KhongDat khongDat) {
    }

    /** Các khung còn chỗ của 1 ngày, xếp theo thứ tự nên đặt. Chỉ đọc, không đặt gì. */
    public List<KhungTrong> khungTrong(Long idChuyenKhoa, Long idBacSi, LocalDate ngay, LocalTime gioMongMuon) {
        List<CaKham> cacCa = idBacSi != null ? phongKhamClient.khungGioTheoNgay(ngay, idBacSi, null)
                : phongKhamClient.khungGioTheoNgay(ngay, null, idChuyenKhoa);
        List<KhungTrong> khung = new ArrayList<>();
        if (idBacSi != null) {
            for (CaKham ca : cacCa) {
                String tenPhong = ca.phongKham() == null ? null : ca.phongKham().tenPhong();
                String tang = ca.phongKham() == null ? null : ca.phongKham().tang();
                for (KhungGio mot : conCho(ca)) {
                    khung.add(new KhungTrong(ca.idLichLamViec(), mot.gioBatDau(), mot.gioKetThuc(), tenPhong, tang));
                }
            }
        } else {
            // Bác sĩ bất kỳ: gộp các ca theo giờ bắt đầu, booking-service chọn bác sĩ còn nhiều chỗ nhất của khung đó
            Map<LocalDateTime, KhungTrong> gop = new TreeMap<>();
            for (CaKham ca : cacCa) {
                for (KhungGio mot : conCho(ca)) {
                    LocalDateTime batDau = thoiDiem(mot.gioBatDau());
                    if (batDau == null) {
                        continue;
                    }
                    KhungTrong daCo = gop.get(batDau);
                    if (daCo == null || laSauHon(mot.gioKetThuc(), daCo.gioKetThuc())) {
                        gop.put(batDau, new KhungTrong(null, mot.gioBatDau(), mot.gioKetThuc(), null, null));
                    }
                }
            }
            khung.addAll(gop.values());
        }
        Comparator<KhungTrong> somTruoc = Comparator.comparing(k -> thoiDiem(k.gioBatDau()),
                Comparator.nullsLast(Comparator.naturalOrder()));
        if (gioMongMuon == null) {
            return khung.stream().filter(k -> thoiDiem(k.gioBatDau()) != null).sorted(somTruoc).toList();
        }
        return khung.stream()
                .filter(k -> thoiDiem(k.gioBatDau()) != null)
                .sorted(Comparator.<KhungTrong>comparingLong(k -> Math.abs(
                        Duration.between(gioMongMuon, thoiDiem(k.gioBatDau()).toLocalTime()).toMinutes()))
                        .thenComparing(somTruoc))
                .toList();
    }

    /** Hồ sơ của chính tài khoản làm người khám; chưa có hồ sơ, thiếu thông tin hay chưa liên kết thì không đặt. */
    public KetQuaBanThan banThan(String token) {
        ThongTinDatLich thongTin;
        try {
            thongTin = cuaToiClient.thongTinDatLich(token);
        } catch (KhongTraCuuDuoc ex) {
            return new KetQuaBanThan(null, KhongDat.chi(LyDoKhongDat.KHONG_KHA_DUNG));
        }
        BanThan banThan = thongTin.banThan();
        if (banThan == null || trong(banThan.hoTen()) || trong(banThan.ngaySinh()) || trong(banThan.gioiTinh())
                || trong(banThan.soDienThoai()) || !"DA_LIEN_KET".equals(banThan.trangThaiLienKet())) {
            return new KetQuaBanThan(null, KhongDat.chi(LyDoKhongDat.HO_SO_CHUA_SAN_SANG));
        }
        return new KetQuaBanThan(new BenhNhanDat(banThan.hoTen(), banThan.ngaySinh(), banThan.gioiTinh(),
                banThan.soDienThoai(), trong(thongTin.emailTaiKhoan()) ? null : thongTin.emailTaiKhoan(),
                thongTin.banThanCoBaoHiemYTeGanNhat(), trong(banThan.diaChi()) ? null : banThan.diaChi()), null);
    }

    /**
     * Đặt khung tốt nhất của ngày; khung đó vừa hết chỗ thì thử thêm 1 khung. Với {@code dungGio} chỉ thử đúng khung bắt
     * đầu lúc {@code gioMongMuon}. Không bao giờ đặt quá 1 lịch.
     */
    public KetQuaDat dat(YeuCauDat yeuCau, NguoiHoi nguoiHoi) {
        List<KhungTrong> ungVien;
        try {
            ungVien = khungTrong(yeuCau.idChuyenKhoa(), yeuCau.idBacSi(), yeuCau.ngay(), yeuCau.gioMongMuon());
        } catch (KhongTraCuuDuoc ex) {
            return KhongDat.chi(LyDoKhongDat.KHONG_KHA_DUNG);
        }
        List<KhungTrong> seThu = yeuCau.dungGio()
                ? ungVien.stream()
                        .filter(k -> yeuCau.gioMongMuon() != null
                                && thoiDiem(k.gioBatDau()).toLocalTime().equals(yeuCau.gioMongMuon()))
                        .limit(1)
                        .toList()
                : ungVien.stream().limit(SO_KHUNG_THU_TOI_DA).toList();
        DatLichBiTuChoi tuChoiCuoi = null;
        for (KhungTrong khung : seThu) {
            DatLichBody body = new DatLichBody(khung.idLichLamViec(),
                    khung.idLichLamViec() == null ? yeuCau.idChuyenKhoa() : null,
                    thoiDiem(khung.gioBatDau()).format(GIO_GUI_DI), yeuCau.benhNhan(), yeuCau.nguoiGiamHo(),
                    yeuCau.lyDoKham(), yeuCau.datChoBanThan(), false);
            try {
                return new DaDat(cuaToiClient.datLich(nguoiHoi.token(), nguoiHoi.diaChiIp(), body));
            } catch (DatLichBiTuChoi ex) {
                if (!laHetKhung(ex.maLoi())) {
                    return new KhongDat(lyDo(ex.maLoi()), ex.thongDiep(), null);
                }
                tuChoiCuoi = ex;
            } catch (KhongRoKetQuaDatLich ex) {
                return KhongDat.chi(LyDoKhongDat.KHONG_RO_KET_QUA);
            } catch (KhongTraCuuDuoc ex) {
                return KhongDat.chi(LyDoKhongDat.KHONG_KHA_DUNG);
            }
        }
        return new KhongDat(LyDoKhongDat.HET_CHO, tuChoiCuoi == null ? null : tuChoiCuoi.thongDiep(),
                yeuCau.dungGio() ? null : ngayConChoGanNhat(yeuCau));
    }

    /**
     * Lịch hẹn của chính người cầm {@code token} có mã tra cứu (ECL-…) này. Ngày trong mã là ngày khám nên tra đúng 1
     * ngày; không thấy thì tra trang lịch sử. Cả 2 danh sách chỉ có lịch của chính tài khoản, nên mã của người khác
     * không bao giờ tìm ra.
     *
     * @throws KhongTraCuuDuoc booking-service lỗi hoặc không gọi được
     */
    public Optional<ChiTietLichHen> timLichTheoMa(String token, String maTraCuu) {
        LichHenCuaToi lich = null;
        LocalDate ngay = ngayTrongMa(maTraCuu);
        if (ngay != null) {
            lich = khopMa(cuaToiClient.lichHenTrongKhoang(token, ngay, ngay), maTraCuu);
        }
        if (lich == null) {
            lich = khopMa(cuaToiClient.lichSuLichHen(token), maTraCuu);
        }
        if (lich == null || trong(lich.maPhieuKham())) {
            return Optional.empty();
        }
        return Optional.of(cuaToiClient.chiTietLichHen(token, lich.maPhieuKham()));
    }

    /**
     * Người khám của lịch cũ cho lịch mới: bản thân theo hồ sơ tài khoản; người khác theo người thân đã lưu cùng họ tên
     * và ngày sinh (kèm người giám hộ đã lưu), không có thì theo thông tin ghi trên lịch cũ, không người giám hộ.
     */
    public KetQuaNguoiKham nguoiKham(String token, ChiTietLichHen chiTiet) {
        LichHenCuaToi lich = chiTiet.lichHen();
        if (lich.laBanThan()) {
            KetQuaBanThan banThan = banThan(token);
            return new KetQuaNguoiKham(banThan.benhNhan(), null, true, banThan.khongDat());
        }
        ThongTinDatLich thongTin;
        try {
            thongTin = cuaToiClient.thongTinDatLich(token);
        } catch (KhongTraCuuDuoc ex) {
            return KetQuaNguoiKham.khong(LyDoKhongDat.KHONG_KHA_DUNG);
        }
        String tenCanTim = chuanHoaTen(lich.hoTenBenhNhan());
        NguoiThan daLuu = thongTin.nguoiThan() == null || tenCanTim.isEmpty() ? null
                : thongTin.nguoiThan().stream()
                        .filter(n -> tenCanTim.equals(chuanHoaTen(n.hoTen())) && n.ngaySinh() != null
                                && n.ngaySinh().equals(chiTiet.ngaySinhBenhNhan()))
                        .findFirst()
                        .orElse(null);
        if (daLuu != null) {
            String gioiTinh = trong(daLuu.gioiTinh()) ? chiTiet.gioiTinhBenhNhan() : daLuu.gioiTinh();
            String soDienThoai = trong(daLuu.soDienThoai()) ? chiTiet.soDienThoaiLienHe() : daLuu.soDienThoai();
            String email = trong(daLuu.email()) ? chiTiet.emailLienHe() : daLuu.email();
            if (trong(gioiTinh) || trong(soDienThoai)) {
                return KetQuaNguoiKham.khong(LyDoKhongDat.HO_SO_CHUA_SAN_SANG);
            }
            boolean coBaoHiem = thongTin.nguoiThanCoBaoHiemYTeGanNhat() != null
                    && thongTin.nguoiThanCoBaoHiemYTeGanNhat().contains(daLuu.id());
            NguoiGiamHoLuu giamHo = daLuu.nguoiGiamHo();
            NguoiGiamHoDat nguoiGiamHo = giamHo != null && !trong(giamHo.hoTen()) && !trong(giamHo.quanHe())
                    && !trong(giamHo.soDienThoai())
                            ? new NguoiGiamHoDat(giamHo.hoTen(), giamHo.quanHe(), giamHo.soDienThoai(),
                                    trong(giamHo.ngaySinh()) ? null : giamHo.ngaySinh())
                            : null;
            return new KetQuaNguoiKham(new BenhNhanDat(daLuu.hoTen(), daLuu.ngaySinh(), gioiTinh, soDienThoai,
                    trong(email) ? null : email, coBaoHiem, trong(daLuu.diaChi()) ? null : daLuu.diaChi()),
                    nguoiGiamHo, false, null);
        }
        if (trong(lich.hoTenBenhNhan()) || trong(chiTiet.ngaySinhBenhNhan()) || trong(chiTiet.gioiTinhBenhNhan())
                || trong(chiTiet.soDienThoaiLienHe())) {
            return KetQuaNguoiKham.khong(LyDoKhongDat.HO_SO_CHUA_SAN_SANG);
        }
        return new KetQuaNguoiKham(new BenhNhanDat(lich.hoTenBenhNhan(), chiTiet.ngaySinhBenhNhan(),
                chiTiet.gioiTinhBenhNhan(), chiTiet.soDienThoaiLienHe(),
                trong(chiTiet.emailLienHe()) ? null : chiTiet.emailLienHe(), null, null), null, false, null);
    }

    /**
     * Ngày còn chỗ gần nhất của bác sĩ từ {@code tuNgay} và khung trống sớm nhất của ngày đó; null khi không có. Ngày
     * "còn chỗ" vẫn có thể không còn khung đặt được (giờ đặt trước tối thiểu, ngày nghỉ) nên xét tối đa 3 ngày.
     *
     * @throws KhongTraCuuDuoc booking-service lỗi hoặc không gọi được
     */
    public DeXuat deXuatGanNhat(Long idBacSi, LocalDate tuNgay) {
        List<String> cacNgay = phongKhamClient.ngayConCho(tuNgay, idBacSi, null).stream()
                .filter(ngay -> ngay.soChoConLai() > 0)
                .map(NgayConCho::ngay)
                .limit(SO_NGAY_DE_XUAT_TOI_DA)
                .toList();
        for (String ngay : cacNgay) {
            LocalDate ngayKham;
            try {
                ngayKham = LocalDate.parse(ngay);
            } catch (DateTimeException ex) {
                continue;
            }
            List<KhungTrong> khung = khungTrong(null, idBacSi, ngayKham, null);
            if (!khung.isEmpty()) {
                return new DeXuat(ngay, khung.get(0));
            }
        }
        return null;
    }

    /** Ngày khám trong mã ECL-yyyyMMdd-…; null khi mã không có dạng đó. */
    private static LocalDate ngayTrongMa(String maTraCuu) {
        Matcher khop = MA_TRA_CUU.matcher(maTraCuu == null ? "" : maTraCuu);
        if (!khop.find()) {
            return null;
        }
        try {
            return LocalDate.parse(khop.group(1), NGAY_TRONG_MA);
        } catch (DateTimeException ex) {
            return null;
        }
    }

    private static LichHenCuaToi khopMa(List<LichHenCuaToi> cacLich, String maTraCuu) {
        return cacLich == null ? null
                : cacLich.stream().filter(l -> l.maTraCuu() != null && l.maTraCuu().equalsIgnoreCase(maTraCuu))
                        .findFirst().orElse(null);
    }

    /** Họ tên để so: bỏ dấu, đ -> d, gộp khoảng trắng, chữ thường (như {@code isSameName} của frontend). */
    private static String chuanHoaTen(String hoTen) {
        if (hoTen == null) {
            return "";
        }
        return Normalizer.normalize(hoTen, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .replaceAll("\\s+", " ")
                .strip()
                .toLowerCase(Locale.ROOT);
    }

    /** Ngày đầu tiên sau ngày xin đặt còn chỗ; null khi không có hoặc không tra được. */
    private String ngayConChoGanNhat(YeuCauDat yeuCau) {
        try {
            List<NgayConCho> cacNgay = yeuCau.idBacSi() != null
                    ? phongKhamClient.ngayConCho(yeuCau.ngay().plusDays(1), yeuCau.idBacSi(), null)
                    : phongKhamClient.ngayConCho(yeuCau.ngay().plusDays(1), null, yeuCau.idChuyenKhoa());
            return cacNgay.stream().filter(ngay -> ngay.soChoConLai() > 0).map(NgayConCho::ngay).findFirst()
                    .orElse(null);
        } catch (KhongTraCuuDuoc ex) {
            return null;
        }
    }

    private static boolean laHetKhung(String maLoi) {
        return "KHUNG_GIO_KHONG_CON_TRONG".equals(maLoi) || "KHUNG_GIO_KHONG_KHA_DUNG".equals(maLoi);
    }

    private static LyDoKhongDat lyDo(String maLoi) {
        return switch (maLoi == null ? "" : maLoi) {
            case "KHUNG_GIO_KHONG_CON_TRONG", "KHUNG_GIO_KHONG_KHA_DUNG" -> LyDoKhongDat.HET_CHO;
            case "VUOT_GIOI_HAN_DAT_LICH" -> LyDoKhongDat.VUOT_GIOI_HAN;
            case "LICH_HEN_TRUNG_GIO" -> LyDoKhongDat.TRUNG_GIO;
            case "THIEU_NGUOI_GIAM_HO", "NGUOI_GIAM_HO_KHONG_HOP_LE" -> LyDoKhongDat.CAN_NGUOI_GIAM_HO;
            case "HO_SO_CHO_XAC_MINH", "THONG_TIN_BENH_NHAN_KHONG_KHOP", "DU_LIEU_KHONG_HOP_LE" ->
                LyDoKhongDat.HO_SO_CHUA_SAN_SANG;
            case "GUI_LAI_QUA_NHANH" -> LyDoKhongDat.QUA_NHIEU_LAN;
            default -> LyDoKhongDat.KHAC;
        };
    }

    private static List<KhungGio> conCho(CaKham ca) {
        return ca.khungGio() == null ? List.of()
                : ca.khungGio().stream().filter(khung -> khung.soChoConLai() > 0).toList();
    }

    private static boolean laSauHon(String gioA, String gioB) {
        LocalDateTime a = thoiDiem(gioA);
        LocalDateTime b = thoiDiem(gioB);
        return a != null && (b == null || a.isAfter(b));
    }

    /** "2026-10-14T08:00:00" hoặc "2026-10-14T08:00"; sai dạng thì null. */
    static LocalDateTime thoiDiem(String gioIso) {
        if (gioIso == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(gioIso);
        } catch (DateTimeException ex) {
            return null;
        }
    }

    private static boolean trong(String chuoi) {
        return chuoi == null || chuoi.isBlank();
    }

}
