package iuh.fit.se.eclinic.chatbot.service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import iuh.fit.se.eclinic.chatbot.client.CongCu;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.DatLichDaDat;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.LanKham;
import iuh.fit.se.eclinic.chatbot.client.DuLieuCuaToiClient.LichHenCuaToi;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.BacSiCongKhai;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.CaKham;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.KhongTraCuuDuoc;
import iuh.fit.se.eclinic.chatbot.client.DuLieuPhongKhamClient.NgaySomNhat;
import iuh.fit.se.eclinic.chatbot.dto.response.GoiYResponse;
import iuh.fit.se.eclinic.chatbot.repository.ChuyenKhoaChiDocRepository;
import iuh.fit.se.eclinic.common.entity.catalog.ChuyenKhoa;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Các hàm tra cứu CỐ ĐỊNH mà mô hình được xin gọi. */
@Component
@RequiredArgsConstructor
public class TraCuuPhongKham {

    public static final String TIM_BAC_SI = "tim_bac_si";
    public static final String XEM_LICH_BAC_SI = "xem_lich_bac_si";

    public static final String LICH_HEN_CUA_TOI = "lich_hen_cua_toi";
    public static final String LAN_KHAM_CUA_TOI = "lan_kham_cua_toi";
    public static final String DAT_LICH_CHO_TOI = "dat_lich_cho_toi";
    public static final String DAT_LICH_THEO_MA = "dat_lich_theo_ma";

    private static final int SO_BAC_SI_GOI_Y = 6;
    private static final int DO_DAI_LY_DO_TOI_DA = 200;
    /** Giới hạn {@code lyDoKham} của booking-service. */
    private static final int DO_DAI_LY_DO_THEO_MA_TOI_DA = 500;
    private static final String NUT_CHON_NGAY = " A button to pick another date on the booking page is shown below your"
            + " answer; mention it.";
    private static final Map<String, Object> KHONG_THAM_SO = Map.of("type", "object", "properties", Map.of());

    private static final List<CongCu> CONG_CU = List.of(
            new CongCu(TIM_BAC_SI,
                    "List the doctors of one specialty of this clinic, each with the earliest day that still has free"
                            + " appointment places. Call it whenever you recommend a specialty.",
                    Map.of("type", "object",
                            "properties", Map.of("idChuyenKhoa", Map.of("type", "integer",
                                    "description", "id of a specialty from the SPECIALTIES list")),
                            "required", List.of("idChuyenKhoa"))),
            new CongCu(XEM_LICH_BAC_SI,
                    "Show one doctor's bookable shifts for 7 days starting at a date: date, room, floor and the one-hour"
                            + " time frames that still have free places. The doctor id must come from tim_bac_si.",
                    Map.of("type", "object",
                            "properties", Map.of(
                                    "idBacSi", Map.of("type", "integer", "description", "doctor id from tim_bac_si"),
                                    "tuNgay", Map.of("type", "string",
                                            "description", "first day, yyyy-MM-dd; omit to start today")),
                            "required", List.of("idBacSi"))));

    /** Chỉ đưa cho mô hình khi {@link NguoiHoi#duocTraCuuCaNhan()}. */
    private static final List<CongCu> CONG_CU_CA_NHAN = List.of(
            new CongCu(LICH_HEN_CUA_TOI,
                    "The signed-in user's OWN upcoming appointments: date, time, doctor, specialty, room and status."
                            + " Takes no arguments; it cannot look up anyone else.",
                    KHONG_THAM_SO),
            new CongCu(LAN_KHAM_CUA_TOI,
                    "The signed-in user's OWN finished visits: date, doctor, specialty and the follow-up date the doctor"
                            + " recommended, if any. Takes no arguments; it cannot look up anyone else.",
                    KHONG_THAM_SO),
            new CongCu(DAT_LICH_CHO_TOI,
                    "Book an appointment for the signed-in user THEMSELVES, with their account's personal details, at"
                            + " the earliest free time of a day (or the free time nearest a preferred time), with any"
                            + " doctor of a specialty or with one named doctor. Call it ONLY when the user explicitly"
                            + " asks you to book, and at most once per message. It cannot book for anyone else.",
                    Map.of("type", "object",
                            "properties", Map.of(
                                    "idChuyenKhoa", Map.of("type", "integer",
                                            "description", "id of a specialty from the SPECIALTIES list"),
                                    "ngay", Map.of("type", "string", "description", "the day, yyyy-MM-dd"),
                                    "lyDoKham", Map.of("type", "string",
                                            "description", "one short sentence, in the user's language, describing"
                                                    + " the user's complaint in their own words; no diagnosis, no name"),
                                    "idBacSi", Map.of("type", "integer",
                                            "description", "optional: a doctor id from tim_bac_si or an earlier note;"
                                                    + " omit for any doctor"),
                                    "gioMongMuon", Map.of("type", "string",
                                            "description", "optional: preferred start time HH:mm; omit for the"
                                                    + " earliest free time")),
                            "required", List.of("idChuyenKhoa", "ngay", "lyDoKham"))),
            new CongCu(DAT_LICH_THEO_MA,
                    "Book a follow-up of the signed-in user's completed visit, or rebook their missed appointment, from"
                            + " the ECL-... ticket code the user wrote: same doctor and same patient as that"
                            + " appointment. A completed visit is booked at once on the recommended follow-up date or"
                            + " on the date given. A missed appointment without a date only PROPOSES the doctor's"
                            + " nearest free time and books nothing. Call it ONLY when the user explicitly asks, and at"
                            + " most once per message.",
                    Map.of("type", "object",
                            "properties", Map.of(
                                    "maTraCuu", Map.of("type", "string",
                                            "description", "the ECL-... code exactly as the user wrote it"),
                                    "ngay", Map.of("type", "string",
                                            "description", "optional, yyyy-MM-dd: only a day the user named, or the"
                                                    + " proposed day they accepted"),
                                    "gio", Map.of("type", "string",
                                            "description", "optional, HH:mm: only a time the user named, or the"
                                                    + " proposed time they accepted"),
                                    "xacNhan", Map.of("type", "string", "enum", List.of("yes", "no"),
                                            "description", "optional: the user's answer to a rebook you proposed")),
                            "required", List.of("maTraCuu"))));
    private static final List<CongCu> CONG_CU_DAY_DU = java.util.stream.Stream
            .concat(CONG_CU.stream(), CONG_CU_CA_NHAN.stream()).toList();

    private final ChuyenKhoaChiDocRepository chuyenKhoaRepository;
    private final DuLieuPhongKhamClient client;
    private final DuLieuCuaToiClient cuaToiClient;
    private final JsonMapper jsonMapper;
    private final DatLichHo datLichHo;

    /**
     * Kết quả 1 lần tra cứu.
     *
     * @param lichHenDaDat lịch vừa đặt cho người chat (1 hàm đặt lịch thành công), còn lại null
     * @param chonNgayKhac nút "chọn ngày khác" khi {@link #DAT_LICH_THEO_MA} không đặt (hoặc người dùng từ chối)
     * @param deXuatDatLai khung đề xuất đặt lại lịch không đến, chưa đặt
     */
    public record KetQua(String choMoHinh, GoiYResponse.ChuyenKhoa chuyenKhoa, List<GoiYResponse.BacSi> bacSi,
            List<GoiYResponse.LichKham> lichKham, List<GoiYResponse.LichHenCuaToi> lichHenCuaToi,
            List<GoiYResponse.LanKham> lanKham, boolean canDongY, GoiYResponse.LichHenCuaToi lichHenDaDat,
            GoiYResponse.ChonNgayKhac chonNgayKhac, GoiYResponse.DeXuatDatLai deXuatDatLai) {

        static KetQua congKhai(String choMoHinh, GoiYResponse.ChuyenKhoa chuyenKhoa, List<GoiYResponse.BacSi> bacSi,
                List<GoiYResponse.LichKham> lichKham) {
            return new KetQua(choMoHinh, chuyenKhoa, bacSi, lichKham, null, null, false, null, null, null);
        }
    }

    /** Các hàm đưa cho mô hình: 2 hàm công khai, thêm 4 hàm "của tôi" khi người chat là bệnh nhân. */
    public List<CongCu> congCu(NguoiHoi nguoiHoi) {
        return nguoiHoi.duocTraCuuCaNhan() ? CONG_CU_DAY_DU : CONG_CU;
    }

    /** Hàm có thể đặt lịch thật: tối đa 1 lời gọi mỗi tin nhắn. */
    public static boolean laDatLich(String ten) {
        return DAT_LICH_CHO_TOI.equals(ten) || DAT_LICH_THEO_MA.equals(ten);
    }

    public KetQua thucHien(String ten, String thamSoJson, NguoiHoi nguoiHoi) {
        if (LICH_HEN_CUA_TOI.equals(ten) || LAN_KHAM_CUA_TOI.equals(ten)) {
            // Tham số của 2 hàm này không được đọc: không có gì trong đó chọn được "của ai"
            return cuaToi(ten, nguoiHoi);
        }
        if (DAT_LICH_CHO_TOI.equals(ten)) {
            // Kiểm tra quyền trước khi đọc tham số, như 2 hàm "của tôi"
            KetQua chan = chanCaNhan(nguoiHoi, "Booking is not available in this chat. Tell the user that signed-in"
                    + " patients can ask you to book, or anyone can book on the booking page. Never pretend to book.");
            if (chan != null) {
                return chan;
            }
        }
        if (DAT_LICH_THEO_MA.equals(ten)) {
            KetQua chan = chanCaNhan(nguoiHoi, "Booking from a ticket code is not available in this chat. Tell the"
                    + " user that signed-in patients can ask you to book a follow-up or rebook from their code, or use"
                    + " the follow-up and rebook buttons in My Appointments, and anyone can book on the booking page."
                    + " Never pretend to book.");
            if (chan != null) {
                return chan;
            }
        }
        JsonNode thamSo;
        try {
            thamSo = jsonMapper.readTree(thamSoJson == null || thamSoJson.isBlank() ? "{}" : thamSoJson);
        } catch (JacksonException ex) {
            return loi("Arguments are not valid JSON.");
        }
        try {
            return switch (ten == null ? "" : ten) {
                case TIM_BAC_SI -> timBacSi(soNguyen(thamSo, "idChuyenKhoa"));
                case XEM_LICH_BAC_SI -> xemLichBacSi(soNguyen(thamSo, "idBacSi"), chuoi(thamSo, "tuNgay"));
                case DAT_LICH_CHO_TOI -> datLichChoToi(thamSo, nguoiHoi);
                case DAT_LICH_THEO_MA -> datLichTheoMa(thamSo, nguoiHoi);
                default -> loi("Unknown function. Only the functions you were given exist: " + TIM_BAC_SI + ", "
                        + XEM_LICH_BAC_SI + (nguoiHoi != null && nguoiHoi.duocTraCuuCaNhan()
                                ? ", " + LICH_HEN_CUA_TOI + ", " + LAN_KHAM_CUA_TOI + ", " + DAT_LICH_CHO_TOI + ", "
                                        + DAT_LICH_THEO_MA
                                : "")
                        + ".");
            };
        } catch (KhongTraCuuDuoc ex) {
            return loi("The clinic data is temporarily unavailable. Tell the user you cannot check doctors or"
                    + " schedules right now and that the booking page shows them. Do not guess.");
        }
    }

    private KetQua timBacSi(Long idChuyenKhoa) {
        ChuyenKhoa chuyenKhoa = idChuyenKhoa == null ? null : chuyenKhoaRepository.findById(idChuyenKhoa).orElse(null);
        if (chuyenKhoa == null) {
            return loi("idChuyenKhoa must be the id of a specialty from the SPECIALTIES list.");
        }
        Map<Long, NgaySomNhat> somNhat = client.ngaySomNhat(idChuyenKhoa).stream()
                .collect(Collectors.toMap(NgaySomNhat::idBacSi, Function.identity(), (a, b) -> a));
        // Bác sĩ còn chỗ sớm nhất đứng trước; bác sĩ hết chỗ đứng cuối (chuỗi ngày ISO so sánh được như chuỗi)
        List<GoiYResponse.BacSi> bacSi = client.timBacSi(idChuyenKhoa).stream()
                .map(b -> {
                    NgaySomNhat ngay = somNhat.get(b.id());
                    return new GoiYResponse.BacSi(b.id(), b.hoTen(), b.hocVi(), b.chucVu(), b.anhDaiDien(),
                            ngay == null ? null : ngay.ngay(), ngay == null ? 0 : ngay.soChoConLai());
                })
                .sorted(Comparator.comparing(GoiYResponse.BacSi::ngaySomNhat,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(SO_BAC_SI_GOI_Y)
                .toList();
        GoiYResponse.ChuyenKhoa goiYChuyenKhoa = new GoiYResponse.ChuyenKhoa(chuyenKhoa.getId(),
                chuyenKhoa.ten(NgonNgu.hienTai()));

        Map<String, Object> choMoHinh = new LinkedHashMap<>();
        choMoHinh.put("specialty", Map.of("id", goiYChuyenKhoa.id(), "name", goiYChuyenKhoa.ten()));
        List<Map<String, Object>> danhSach = new ArrayList<>();
        for (GoiYResponse.BacSi b : bacSi) {
            Map<String, Object> mot = new LinkedHashMap<>();
            mot.put("id", b.id());
            mot.put("name", b.hoTen());
            mot.put("degree", b.hocVi());
            mot.put("position", b.chucVu());
            mot.put("earliestDayWithFreePlaces", b.ngaySomNhat() == null ? "none in the booking window"
                    : b.ngaySomNhat() + " (" + tenThu(b.ngaySomNhat()) + ")");
            mot.put("freePlacesThatDay", b.soChoConLai());
            danhSach.add(mot);
        }
        choMoHinh.put("doctors", danhSach);
        if (danhSach.isEmpty()) {
            choMoHinh.put("note", "This specialty has no doctor taking appointments right now. Say so.");
        }
        return KetQua.congKhai(jsonMapper.writeValueAsString(choMoHinh), goiYChuyenKhoa, bacSi, null);
    }

    private KetQua xemLichBacSi(Long idBacSi, String tuNgay) {
        if (idBacSi == null) {
            return loi("idBacSi must be a doctor id returned by " + TIM_BAC_SI + ".");
        }
        LocalDate homNay = LocalDate.now();
        LocalDate tu = homNay;
        if (tuNgay != null && !tuNgay.isBlank()) {
            try {
                tu = LocalDate.parse(tuNgay.trim());
            } catch (DateTimeException ex) {
                return loi("tuNgay must be a date written yyyy-MM-dd.");
            }
            if (tu.isBefore(homNay)) {
                tu = homNay;
            }
        }
        BacSiCongKhai bacSi = client.layBacSi(idBacSi).orElse(null);
        if (bacSi == null) {
            return loi("No doctor with that id takes appointments. Use an id returned by " + TIM_BAC_SI + ".");
        }

        List<GoiYResponse.LichKham> lichKham = new ArrayList<>();
        List<Map<String, Object>> choMoHinhCacCa = new ArrayList<>();
        for (CaKham ca : client.lichBacSi(idBacSi, tu)) {
            List<GoiYResponse.KhungGio> conCho = ca.khungGio() == null ? List.of() : ca.khungGio().stream()
                    .filter(khung -> khung.soChoConLai() > 0)
                    .map(khung -> new GoiYResponse.KhungGio(khung.gioBatDau(), khung.gioKetThuc(),
                            khung.soChoConLai()))
                    .toList();
            if (conCho.isEmpty()) {
                continue;
            }
            String tenPhong = ca.phongKham() == null ? null : ca.phongKham().tenPhong();
            String tang = ca.phongKham() == null ? null : ca.phongKham().tang();
            lichKham.add(new GoiYResponse.LichKham(bacSi.id(), bacSi.hoTen(), ca.idLichLamViec(), ca.ngay(), tenPhong,
                    tang, conCho));

            Map<String, Object> mot = new LinkedHashMap<>();
            mot.put("date", ca.ngay() + " (" + tenThu(ca.ngay()) + ")");
            mot.put("room", tenPhong);
            mot.put("floor", tang);
            mot.put("freeTimeFrames", conCho.stream()
                    .map(khung -> gio(khung.gioBatDau()) + "-" + gio(khung.gioKetThuc()) + " (" + khung.soChoConLai()
                            + " free)")
                    .toList());
            choMoHinhCacCa.add(mot);
        }
        Map<String, Object> choMoHinh = new LinkedHashMap<>();
        choMoHinh.put("doctor", Map.of("id", bacSi.id(), "name", bacSi.hoTen()));
        choMoHinh.put("from", tu.toString());
        choMoHinh.put("to", tu.plusDays(6).toString());
        choMoHinh.put("shiftsWithFreePlaces", choMoHinhCacCa);
        if (choMoHinhCacCa.isEmpty()) {
            choMoHinh.put("note", "No free place in these 7 days. Say so; you may check a later week.");
        }
        GoiYResponse.ChuyenKhoa chuyenKhoa = bacSi.idChuyenKhoa() == null ? null
                : new GoiYResponse.ChuyenKhoa(bacSi.idChuyenKhoa(), bacSi.tenChuyenKhoa());
        return KetQua.congKhai(jsonMapper.writeValueAsString(choMoHinh), chuyenKhoa, null, lichKham);
    }

    /** Lỗi khi không phải bệnh nhân của phiên, xin đồng ý khi chưa đồng ý; null là được đọc dữ liệu cá nhân. */
    private KetQua chanCaNhan(NguoiHoi nguoiHoi, String khongDuoc) {
        if (nguoiHoi == null || !nguoiHoi.duocTraCuuCaNhan()) {
            return loi(khongDuoc);
        }
        if (!nguoiHoi.daDongY()) {
            return new KetQua(null, null, null, null, null, null, true, null, null, null);
        }
        return null;
    }

    private KetQua cuaToi(String ten, NguoiHoi nguoiHoi) {
        KetQua chan = chanCaNhan(nguoiHoi, "Personal data is not available in this chat. Tell the user that signed-in"
                + " patients see their appointments and visit history on the site. Do not guess.");
        if (chan != null) {
            return chan;
        }
        try {
            return LICH_HEN_CUA_TOI.equals(ten) ? lichHenCuaToi(nguoiHoi.token()) : lanKhamCuaToi(nguoiHoi.token());
        } catch (KhongTraCuuDuoc ex) {
            return loi("The user's appointments are temporarily unavailable. Tell the user you cannot check them right"
                    + " now and that the appointment list on the site shows them. Do not guess.");
        }
    }

    private KetQua lichHenCuaToi(String token) {
        List<GoiYResponse.LichHenCuaToi> the = new ArrayList<>();
        List<Map<String, Object>> choMoHinhCacLich = new ArrayList<>();
        for (LichHenCuaToi lich : cuaToiClient.lichHenSapToi(token)) {
            String hoTenBacSi = lich.bacSi() == null ? null : lich.bacSi().hoTen();
            String tenPhong = lich.phongKham() == null ? null : lich.phongKham().tenPhong();
            String tang = lich.phongKham() == null ? null : lich.phongKham().tang();
            the.add(new GoiYResponse.LichHenCuaToi(lich.maPhieuKham(), lich.maTraCuu(), lich.linkPhieuKham(),
                    lich.trangThai(), lich.ngay(), lich.gioBatDauKhung(), lich.gioKetThucKhung(), hoTenBacSi,
                    lich.tenChuyenKhoa(), tenPhong, tang, lich.hoTenBenhNhan(), lich.laBanThan(), lich.canDoiLich()));

            // Cho mô hình: không họ tên bệnh nhân, không mã nào
            Map<String, Object> mot = new LinkedHashMap<>();
            mot.put("date", lich.ngay() + " (" + tenThu(lich.ngay()) + ")");
            mot.put("time", gio(lich.gioBatDauKhung()) + "-" + gio(lich.gioKetThucKhung()));
            mot.put("doctor", hoTenBacSi);
            mot.put("specialty", lich.tenChuyenKhoa());
            mot.put("room", tenPhong);
            mot.put("floor", tang);
            mot.put("status", lich.canDoiLich()
                    ? "the doctor's shift was cancelled: the user must reschedule or cancel this appointment"
                    : "confirmed");
            mot.put("forWhom", lich.laBanThan() ? "the user" : "another person the user booked for");
            choMoHinhCacLich.add(mot);
        }
        Map<String, Object> choMoHinh = new LinkedHashMap<>();
        choMoHinh.put("upcomingAppointments", choMoHinhCacLich);
        choMoHinh.put("note", choMoHinhCacLich.isEmpty() ? "The user has no upcoming appointment. Say so."
                : "Nearest first, at most 10. The site shows each one as a card with the patient name and booking"
                        + " code, which you do not have.");
        return new KetQua(jsonMapper.writeValueAsString(choMoHinh), null, null, null, the, null, false, null, null,
                null);
    }

    private KetQua lanKhamCuaToi(String token) {
        List<GoiYResponse.LanKham> the = new ArrayList<>();
        List<Map<String, Object>> choMoHinhCacLan = new ArrayList<>();
        for (LanKham lan : cuaToiClient.lanKham(token)) {
            LichHenCuaToi lich = lan.lichHen();
            if (lich == null) {
                continue;
            }
            String hoTenBacSi = lich.bacSi() == null ? null : lich.bacSi().hoTen();
            String taiKham = lan.ketQua() == null ? null : lan.ketQua().ngayTaiKhamDeXuat();
            the.add(new GoiYResponse.LanKham(lich.maPhieuKham(), lich.maTraCuu(), lich.ngay(), hoTenBacSi,
                    lich.tenChuyenKhoa(), lich.hoTenBenhNhan(), lich.laBanThan(), taiKham));

            Map<String, Object> mot = new LinkedHashMap<>();
            mot.put("date", lich.ngay() + " (" + tenThu(lich.ngay()) + ")");
            mot.put("doctor", hoTenBacSi);
            mot.put("specialty", lich.tenChuyenKhoa());
            mot.put("forWhom", lich.laBanThan() ? "the user" : "another person the user booked for");
            mot.put("followUpDateRecommended", taiKham == null ? "none" : taiKham + " (" + tenThu(taiKham) + ")");
            choMoHinhCacLan.add(mot);
        }
        Map<String, Object> choMoHinh = new LinkedHashMap<>();
        choMoHinh.put("finishedVisits", choMoHinhCacLan);
        choMoHinh.put("note", choMoHinhCacLan.isEmpty() ? "The user has no finished visit on record. Say so."
                : "Latest first, at most 10. A follow-up date is a recommendation only: no appointment is booked for"
                        + " it. Diagnosis, advice and prescription are on the visit history page; you do not have them.");
        return new KetQua(jsonMapper.writeValueAsString(choMoHinh), null, null, null, null, the, false, null, null,
                null);
    }

    /** Lời gọi đặt lịch thứ 2 trở đi trong cùng 1 tin nhắn: không gọi booking-service. */
    public KetQua motLanDatMoiTinNhan() {
        return loi("Only one booking call per message. Do not call " + DAT_LICH_CHO_TOI + " or " + DAT_LICH_THEO_MA
                + " again; reply to the user.");
    }

    /** Đặt cho chính người chat; mọi quy tắc đặt lịch (tuổi, giới hạn, trùng giờ) do booking-service quyết. */
    private KetQua datLichChoToi(JsonNode thamSo, NguoiHoi nguoiHoi) {
        Long idChuyenKhoa = soNguyen(thamSo, "idChuyenKhoa");
        ChuyenKhoa chuyenKhoa = idChuyenKhoa == null ? null : chuyenKhoaRepository.findById(idChuyenKhoa).orElse(null);
        if (chuyenKhoa == null) {
            return loi("idChuyenKhoa must be the id of a specialty from the SPECIALTIES list. Nothing was booked.");
        }
        LocalDate ngay;
        try {
            ngay = LocalDate.parse(String.valueOf(chuoi(thamSo, "ngay")).strip());
        } catch (DateTimeException ex) {
            return loi("ngay must be a date written yyyy-MM-dd. Nothing was booked.");
        }
        if (ngay.isBefore(LocalDate.now())) {
            return loi("ngay is in the past. Nothing was booked; ask the user which day they want.");
        }
        LocalTime gioMongMuon = null;
        String gio = chuoi(thamSo, "gioMongMuon");
        if (gio != null && !gio.isBlank()) {
            try {
                gioMongMuon = LocalTime.parse(gio.strip());
            } catch (DateTimeException ex) {
                return loi("gioMongMuon must be a time written HH:mm, or omitted. Nothing was booked.");
            }
        }
        String lyDoKham = chuoi(thamSo, "lyDoKham");
        lyDoKham = lyDoKham == null ? "" : lyDoKham.replaceAll("\\s+", " ").strip();
        if (lyDoKham.isEmpty()) {
            return loi("lyDoKham is required: one short sentence about the user's complaint. Nothing was booked.");
        }
        if (lyDoKham.length() > DO_DAI_LY_DO_TOI_DA) {
            lyDoKham = lyDoKham.substring(0, DO_DAI_LY_DO_TOI_DA).strip();
        }
        Long idBacSi = soNguyen(thamSo, "idBacSi");
        String hoTenBacSi = null;
        String tenChuyenKhoa = chuyenKhoa.ten(NgonNgu.hienTai());
        GoiYResponse.ChuyenKhoa goiYChuyenKhoa = new GoiYResponse.ChuyenKhoa(chuyenKhoa.getId(), tenChuyenKhoa);
        if (thamSo.get("idBacSi") != null && !thamSo.get("idBacSi").isNull() && idBacSi == null) {
            return loi("idBacSi must be a doctor id returned by " + TIM_BAC_SI + ", or omitted. Nothing was booked.");
        }
        if (idBacSi != null) {
            BacSiCongKhai bacSi = client.layBacSi(idBacSi).orElse(null);
            if (bacSi == null) {
                return loi("No doctor with that id takes appointments. Use an id returned by " + TIM_BAC_SI
                        + ", or omit idBacSi for any doctor. Nothing was booked.");
            }
            hoTenBacSi = bacSi.hoTen();
            if (bacSi.tenChuyenKhoa() != null) {
                tenChuyenKhoa = bacSi.tenChuyenKhoa();
            }
            if (bacSi.idChuyenKhoa() != null) {
                goiYChuyenKhoa = new GoiYResponse.ChuyenKhoa(bacSi.idChuyenKhoa(), tenChuyenKhoa);
            }
        }

        DatLichHo.KetQuaBanThan banThan = datLichHo.banThan(nguoiHoi.token());
        DatLichHo.KetQuaDat ketQua = banThan.khongDat() != null ? banThan.khongDat()
                : datLichHo.dat(new DatLichHo.YeuCauDat(goiYChuyenKhoa.id(), idBacSi, ngay, gioMongMuon,
                        banThan.benhNhan(), null, true, lyDoKham, false), nguoiHoi);
        if (ketQua instanceof DatLichHo.DaDat daDat) {
            return daDat(daDat.lich(), tenChuyenKhoa, hoTenBacSi, true, null);
        }
        return khongDat((DatLichHo.KhongDat) ketQua, goiYChuyenKhoa, ngay, idBacSi != null, null, false, true);
    }

    /**
     * Tái khám (lượt đã khám) hoặc đặt lại (lịch không đến) theo mã ECL người dùng viết: cùng bác sĩ, cùng người khám.
     * Trạng thái của lịch cũ quyết định làm gì, không phải mô hình. Lịch không đến mà chưa có ngày thì chỉ đề xuất.
     */
    private KetQua datLichTheoMa(JsonNode thamSo, NguoiHoi nguoiHoi) {
        String maVao = chuoi(thamSo, "maTraCuu");
        Matcher khopMa = DatLichHo.MA_TRA_CUU.matcher(maVao == null ? "" : maVao);
        if (!khopMa.find()) {
            return loi("maTraCuu must be the ECL-yyyyMMdd-digits code the user wrote. Nothing was booked. Never invent"
                    + " or complete a code: tell the user the code is on the appointment in My Appointments, where the"
                    + " follow-up and rebook buttons also are.");
        }
        String maTraCuu = khopMa.group().toUpperCase(Locale.ROOT);
        LocalDate homNay = LocalDate.now();
        LocalDate ngay = null;
        String ngayVao = chuoi(thamSo, "ngay");
        if (ngayVao != null && !ngayVao.isBlank()) {
            try {
                ngay = LocalDate.parse(ngayVao.strip());
            } catch (DateTimeException ex) {
                return loi("ngay must be a date written yyyy-MM-dd, or omitted. Nothing was booked.");
            }
            if (ngay.isBefore(homNay)) {
                return loi("ngay is in the past. Nothing was booked; ask the user which day they want.");
            }
        }
        LocalTime gioMuon = null;
        String gioVao = chuoi(thamSo, "gio");
        if (gioVao != null && !gioVao.isBlank()) {
            try {
                gioMuon = LocalTime.parse(gioVao.strip());
            } catch (DateTimeException ex) {
                return loi("gio must be a time written HH:mm, or omitted. Nothing was booked.");
            }
        }
        String xacNhan = chuoi(thamSo, "xacNhan");
        xacNhan = xacNhan == null || xacNhan.isBlank() ? null : xacNhan.strip().toLowerCase(Locale.ROOT);
        if (xacNhan != null && !"yes".equals(xacNhan) && !"no".equals(xacNhan)) {
            return loi("xacNhan must be \"yes\", \"no\" or omitted. Nothing was booked.");
        }
        boolean dongY = "yes".equals(xacNhan);
        if (dongY && (ngay == null || gioMuon == null)) {
            return loi("With xacNhan \"yes\" pass the ngay and gio from your proposal note. Nothing was booked.");
        }

        DuLieuCuaToiClient.ChiTietLichHen chiTiet;
        try {
            chiTiet = datLichHo.timLichTheoMa(nguoiHoi.token(), maTraCuu).orElse(null);
        } catch (KhongTraCuuDuoc ex) {
            return loi("The user's appointments are temporarily unavailable. Nothing was booked. Tell the user you"
                    + " cannot check this code right now and that My Appointments has the follow-up and rebook"
                    + " buttons. Do not guess.");
        }
        if (chiTiet == null || chiTiet.lichHen() == null) {
            return loi("No appointment of this user has code " + maTraCuu + ". Nothing was booked. Ask the user to"
                    + " check the code (My Appointments lists their appointments).");
        }
        LichHenCuaToi lichCu = chiTiet.lichHen();
        String trangThai = lichCu.trangThai() == null ? "" : lichCu.trangThai();
        boolean laTaiKham = "DA_HOAN_THANH".equals(trangThai);
        if (!laTaiKham && !"KHONG_DEN".equals(trangThai)) {
            String lyDo = switch (trangThai) {
                case "DA_XAC_NHAN" -> "This appointment is still upcoming; the user can reschedule it from My"
                        + " Appointments.";
                case "DA_HUY", "BI_TU_CHOI", "QUAN_TRI_HUY", "DA_HUY_DO_DOI_LICH" -> "This appointment was cancelled;"
                        + " the user can book a new one on the booking page or ask you to book.";
                default -> "Only a completed visit can be followed up and only a missed appointment can be rebooked.";
            };
            return loi("Nothing was booked. " + lyDo + " Relay this briefly.");
        }
        Long idBacSi = lichCu.bacSi() == null ? null : lichCu.bacSi().id();
        if (idBacSi == null) {
            return loi("This appointment has no doctor to book with. Nothing was booked. Tell the user to use the"
                    + " booking page.");
        }
        String hoTenBacSi = lichCu.bacSi().hoTen();
        String tenChuyenKhoa = lichCu.tenChuyenKhoa();
        GoiYResponse.ChonNgayKhac nut = new GoiYResponse.ChonNgayKhac(laTaiKham ? "followup" : "rebook",
                lichCu.maPhieuKham(), lichCu.maTraCuu(), idBacSi, laTaiKham);
        if ("no".equals(xacNhan)) {
            return tuChoiDatLai(nut);
        }

        LocalTime gio = gioMuon;
        if (laTaiKham && ngay == null) {
            String deXuat = chiTiet.ketQua() == null ? null : chiTiet.ketQua().ngayTaiKhamDeXuat();
            if (deXuat == null || deXuat.isBlank()) {
                return loi("This completed visit has no recommended follow-up date. Nothing was booked. Ask the user"
                        + " in one short question which day they want, then call " + DAT_LICH_THEO_MA
                        + " again with that ngay.");
            }
            try {
                ngay = LocalDate.parse(deXuat);
            } catch (DateTimeException ex) {
                return loi("The recommended follow-up date could not be read. Nothing was booked. Ask the user which"
                        + " day they want.");
            }
            if (ngay.isBefore(homNay)) {
                return khongDatCoNut("The recommended follow-up date " + ngay + " (" + tenThu(ngay.toString())
                        + ") has passed.", nut);
            }
        }
        if (laTaiKham && gio == null) {
            // Tái khám: cùng giờ với lượt khám cũ, không trống thì giờ trống gần nhất trong ngày
            LocalDateTime batDauCu = DatLichHo.thoiDiem(lichCu.gioBatDauKhung());
            gio = batDauCu == null ? null : batDauCu.toLocalTime();
        }

        DatLichHo.KetQuaNguoiKham nguoiKham = datLichHo.nguoiKham(nguoiHoi.token(), chiTiet);
        if (nguoiKham.khongDat() != null) {
            return khongDat(nguoiKham.khongDat(), null, ngay, true, nut, false, lichCu.laBanThan());
        }
        if (ngay == null) {
            // Đặt lại lịch không đến, chưa có ngày: chỉ đề xuất, không đặt
            DatLichHo.DeXuat deXuat;
            try {
                deXuat = datLichHo.deXuatGanNhat(idBacSi, homNay);
            } catch (KhongTraCuuDuoc ex) {
                return khongDat(new DatLichHo.KhongDat(DatLichHo.LyDoKhongDat.KHONG_KHA_DUNG, null, null), null,
                        homNay, true, nut, false, lichCu.laBanThan());
            }
            if (deXuat == null) {
                return khongDatCoNut("This doctor has no free time in the booking window.", nut);
            }
            return deXuatDatLai(deXuat, lichCu, hoTenBacSi, tenChuyenKhoa, idBacSi);
        }

        String lyDoGoc = lichCu.lyDoKham() == null ? "" : lichCu.lyDoKham().replaceAll("\\s+", " ").strip();
        String lyDoKham = (laTaiKham ? "Tái khám theo phiếu " + lichCu.maTraCuu()
                : "Đặt lại lịch đã lỡ (" + lichCu.maTraCuu() + ")") + (lyDoGoc.isEmpty() ? "" : ": " + lyDoGoc);
        if (lyDoKham.length() > DO_DAI_LY_DO_THEO_MA_TOI_DA) {
            lyDoKham = lyDoKham.substring(0, DO_DAI_LY_DO_THEO_MA_TOI_DA).strip();
        }
        DatLichHo.KetQuaDat ketQua = datLichHo.dat(new DatLichHo.YeuCauDat(null, idBacSi, ngay, gio,
                nguoiKham.benhNhan(), nguoiKham.nguoiGiamHo(), nguoiKham.datChoBanThan(), lyDoKham, dongY),
                nguoiHoi);
        if (ketQua instanceof DatLichHo.DaDat daDat) {
            return daDat(daDat.lich(), tenChuyenKhoa, hoTenBacSi, lichCu.laBanThan(),
                    laTaiKham ? "follow-up appointment" : "rebooked appointment");
        }
        return khongDat((DatLichHo.KhongDat) ketQua, null, ngay, true, nut, dongY, lichCu.laBanThan());
    }

    /** Đề xuất khung đặt lại cho lịch không đến: thẻ đề xuất + ghi chú để lượt sau đặt đúng khung đó. */
    private KetQua deXuatDatLai(DatLichHo.DeXuat deXuat, LichHenCuaToi lichCu, String hoTenBacSi, String tenChuyenKhoa,
            Long idBacSi) {
        DatLichHo.KhungTrong khung = deXuat.khung();
        GoiYResponse.DeXuatDatLai the = new GoiYResponse.DeXuatDatLai(lichCu.maTraCuu(), idBacSi, hoTenBacSi,
                tenChuyenKhoa, deXuat.ngay(), khung.gioBatDau(), khung.gioKetThuc(), khung.tenPhong(), khung.tang());
        String gioBatDau = gio(khung.gioBatDau());

        Map<String, Object> deXuatChoMoHinh = new LinkedHashMap<>();
        deXuatChoMoHinh.put("date", deXuat.ngay() + " (" + tenThu(deXuat.ngay()) + ")");
        deXuatChoMoHinh.put("time", gioBatDau + "-" + gio(khung.gioKetThuc()));
        deXuatChoMoHinh.put("doctor", hoTenBacSi);
        deXuatChoMoHinh.put("specialty", tenChuyenKhoa);
        deXuatChoMoHinh.put("room", khung.tenPhong());
        deXuatChoMoHinh.put("floor", khung.tang());
        Map<String, Object> choMoHinh = new LinkedHashMap<>();
        choMoHinh.put("proposal", deXuatChoMoHinh);
        choMoHinh.put("forWhom", lichCu.laBanThan() ? "the user" : "another person the user booked for");
        choMoHinh.put("note", "Nothing is booked yet. This is the doctor's nearest free time for rebooking the missed"
                + " appointment; the site shows it as a card under your answer. Ask the user in one short question to"
                + " confirm this date and time, and do not say it is booked. If they agree, call " + DAT_LICH_THEO_MA
                + " with maTraCuu " + lichCu.maTraCuu() + ", ngay " + deXuat.ngay() + ", gio " + gioBatDau
                + " and xacNhan \"yes\". If they decline, call it with xacNhan \"no\". If they name another day, call"
                + " it with that ngay.");
        return new KetQua(jsonMapper.writeValueAsString(choMoHinh), null, null, null, null, null, false, null, null,
                the);
    }

    /** Người dùng không đồng ý khung đề xuất: không đặt, hiện nút chọn ngày khác. */
    private KetQua tuChoiDatLai(GoiYResponse.ChonNgayKhac nut) {
        Map<String, Object> choMoHinh = new LinkedHashMap<>();
        choMoHinh.put("declined", true);
        choMoHinh.put("note", "Nothing was booked. A button to pick another date on the booking page is shown under"
                + " your answer. Say so briefly.");
        return new KetQua(jsonMapper.writeValueAsString(choMoHinh), null, null, null, null, null, false, null, nut,
                null);
    }

    /** Không đặt vì lý do do chatbot tự xác định (không qua booking-service), kèm nút chọn ngày khác. */
    private KetQua khongDatCoNut(String lyDo, GoiYResponse.ChonNgayKhac nut) {
        String loi = "Nothing was booked. " + lyDo + " Relay this reason briefly. Do not try another date, time or"
                + " doctor unless the user asks." + NUT_CHON_NGAY;
        return new KetQua(jsonMapper.writeValueAsString(Map.of("error", loi)), null, null, null, null, null, false,
                null, nut, null);
    }

    /**
     * @param laBanThan lịch đặt cho chính người dùng
     * @param loai      "follow-up appointment" / "rebooked appointment" cho {@link #DAT_LICH_THEO_MA}; null cho
     *                  {@link #DAT_LICH_CHO_TOI}
     */
    private KetQua daDat(DatLichDaDat lich, String tenChuyenKhoa, String hoTenBacSiDaChon, boolean laBanThan,
            String loai) {
        String hoTenBacSi = lich.bacSi() != null && lich.bacSi().hoTen() != null ? lich.bacSi().hoTen()
                : hoTenBacSiDaChon;
        String tenPhong = lich.phongKham() == null ? null : lich.phongKham().tenPhong();
        String tang = lich.phongKham() == null ? null : lich.phongKham().tang();
        GoiYResponse.LichHenCuaToi the = new GoiYResponse.LichHenCuaToi(lich.maPhieuKham(), lich.maTraCuu(),
                lich.linkPhieuKham(), lich.trangThai(), lich.ngay(), lich.gioBatDauKhung(), lich.gioKetThucKhung(),
                hoTenBacSi, tenChuyenKhoa, tenPhong, tang, lich.hoTenBenhNhan(), laBanThan, false);

        // Cho mô hình: không họ tên bệnh nhân, không mã, không link
        Map<String, Object> daDat = new LinkedHashMap<>();
        daDat.put("date", lich.ngay() + " (" + tenThu(lich.ngay()) + ")");
        daDat.put("time", gio(lich.gioBatDauKhung()) + "-" + gio(lich.gioKetThucKhung()));
        daDat.put("doctor", hoTenBacSi);
        daDat.put("specialty", tenChuyenKhoa);
        daDat.put("room", tenPhong);
        daDat.put("floor", tang);
        daDat.put("doctorAssignedByClinic", lich.bacSiDoPhongKhamXep());
        if (loai != null) {
            daDat.put("kind", loai);
            daDat.put("forWhom", laBanThan ? "the user" : "another person the user booked for");
        }
        Map<String, Object> choMoHinh = new LinkedHashMap<>();
        choMoHinh.put("booked", daDat);
        choMoHinh.put("note", "The " + (loai == null ? "appointment" : loai) + " is booked for "
                + (laBanThan ? "the user" : "the same person as the earlier appointment (the card shows who)")
                + ". The site shows it under your answer as a card with the booking code and the ticket link, which"
                + " you do not have. Confirm it in one or two short sentences from these details. Do not book again.");
        return new KetQua(jsonMapper.writeValueAsString(choMoHinh), null, null, null, null, null, false, the, null,
                null);
    }

    /**
     * @param chuyenKhoa nút "đặt lịch chuyên khoa này" ({@link #DAT_LICH_CHO_TOI}); null khi có {@code nut}
     * @param nut        nút "chọn ngày khác" ({@link #DAT_LICH_THEO_MA}); null cho {@link #DAT_LICH_CHO_TOI}
     * @param dungGio    đặt đúng khung đã đề xuất
     * @param laBanThan  người khám là chính người dùng
     */
    private KetQua khongDat(DatLichHo.KhongDat khongDat, GoiYResponse.ChuyenKhoa chuyenKhoa, LocalDate ngay,
            boolean bacSiDichDanh, GoiYResponse.ChonNgayKhac nut, boolean dungGio, boolean laBanThan) {
        String lyDo = switch (khongDat.lyDo()) {
            case HET_CHO -> dungGio ? "The proposed time is no longer free."
                    : (bacSiDichDanh ? "This doctor has" : "This specialty has") + " no free time on " + ngay + " ("
                            + tenThu(ngay.toString()) + ").";
            case VUOT_GIOI_HAN -> "The user has reached the clinic's limit on appointments for this period.";
            case TRUNG_GIO -> "The user already has an appointment at that time.";
            case CAN_NGUOI_GIAM_HO -> "The patient is under 18, so a guardian's details are needed; that can only be"
                    + " done on the booking page.";
            case HO_SO_CHUA_SAN_SANG -> laBanThan
                    ? "The user's patient profile is incomplete (name, date of birth, gender or phone missing), not"
                            + " verified yet, or does not match; the user can complete it in their profile or book on"
                            + " the booking page."
                    : "The patient's details saved for that appointment are incomplete or were not accepted; the"
                            + " booking page lets the user check them.";
            case QUA_NHIEU_LAN -> "Too many bookings were made from this connection in a short time; the user can try"
                    + " again later.";
            case KHONG_RO_KET_QUA -> "The booking system did not answer in time, so it is UNKNOWN whether the"
                    + " appointment was booked. Tell the user to check their appointment list before asking again."
                    + " Do not call " + DAT_LICH_CHO_TOI + " or " + DAT_LICH_THEO_MA + " again.";
            case KHONG_KHA_DUNG -> "The booking system is temporarily unavailable.";
            case KHAC -> "The clinic's booking system refused the booking.";
        };
        boolean khongRo = khongDat.lyDo() == DatLichHo.LyDoKhongDat.KHONG_RO_KET_QUA;
        String cuoi;
        if (nut == null) {
            cuoi = " The booking page link shown below your answer lets them pick a time themselves.";
        } else {
            // Không rõ đã đặt chưa: không mời đặt lại, kẻo đặt trùng
            cuoi = khongRo ? "" : NUT_CHON_NGAY;
        }
        Map<String, Object> loi = new LinkedHashMap<>();
        loi.put("error", (khongRo ? "" : "Nothing was booked. ") + lyDo
                + " Relay this reason briefly. Do not try another date, time or doctor unless the user asks." + cuoi);
        if (khongDat.ngayConChoGanNhat() != null) {
            loi.put("nearestDayWithFreePlaces",
                    khongDat.ngayConChoGanNhat() + " (" + tenThu(khongDat.ngayConChoGanNhat()) + ")");
        }
        if (khongDat.thongDiep() != null && !khongDat.thongDiep().isBlank()) {
            loi.put("bookingServiceMessage", khongDat.thongDiep());
        }
        if (nut == null) {
            return KetQua.congKhai(jsonMapper.writeValueAsString(loi), chuyenKhoa, null, null);
        }
        return new KetQua(jsonMapper.writeValueAsString(loi), null, null, null, null, null, false, null,
                khongRo ? null : nut, null);
    }

    private KetQua loi(String thongBao) {
        return KetQua.congKhai(jsonMapper.writeValueAsString(Map.of("error", thongBao)), null, null, null);
    }

    /** Số nguyên dương viết dạng số hoặc dạng chuỗi chữ số; mọi dạng khác là null. */
    private static Long soNguyen(JsonNode thamSo, String ten) {
        JsonNode giaTri = thamSo.get(ten);
        if (giaTri == null) {
            return null;
        }
        if (giaTri.isIntegralNumber() && giaTri.canConvertToLong()) {
            return giaTri.longValue() > 0 ? giaTri.longValue() : null;
        }
        if (giaTri.isString() && giaTri.asString().strip().matches("[1-9]\\d{0,17}")) {
            return Long.valueOf(giaTri.asString().strip());
        }
        return null;
    }

    private static String chuoi(JsonNode thamSo, String ten) {
        JsonNode giaTri = thamSo.get(ten);
        return giaTri != null && giaTri.isString() ? giaTri.asString() : null;
    }

    /** Tên thứ theo ngôn ngữ của request, để mô hình không phải tự tính thứ từ ngày. */
    private static String tenThu(String ngayIso) {
        try {
            return LocalDate.parse(ngayIso).getDayOfWeek().getDisplayName(TextStyle.FULL, NgonNgu.hienTai().locale());
        } catch (DateTimeException ex) {
            return "";
        }
    }

    /** "2026-10-14T08:00:00" -> "08:00". */
    private static String gio(String gioIso) {
        try {
            return LocalDateTime.parse(gioIso).toLocalTime().toString().substring(0, 5);
        } catch (DateTimeException | IndexOutOfBoundsException ex) {
            return gioIso;
        }
    }

}
