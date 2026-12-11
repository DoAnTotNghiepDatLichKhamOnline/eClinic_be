package iuh.fit.se.eclinic.booking.service.impl;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.response.CaLamViecResponse;
import iuh.fit.se.eclinic.booking.dto.response.GioLamTheoTuanResponse;
import iuh.fit.se.eclinic.booking.dto.response.GioLamTheoTuanResponse.GioLamCuaBacSi;
import iuh.fit.se.eclinic.booking.dto.response.GioLamTheoTuanResponse.Tuan;
import iuh.fit.se.eclinic.booking.dto.response.LichHenTrongCaResponse;
import iuh.fit.se.eclinic.booking.dto.response.LichSuCaResponse;
import iuh.fit.se.eclinic.booking.mapper.CaKhamMapper;
import iuh.fit.se.eclinic.booking.mapper.LichHenMapper;
import iuh.fit.se.eclinic.booking.mapper.LichLamViecMapper;
import iuh.fit.se.eclinic.booking.mapper.LichSuCaMapper;
import iuh.fit.se.eclinic.booking.repository.BacSiChiDocRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.repository.LichLamViecRepository;
import iuh.fit.se.eclinic.booking.repository.LichLamViecRepository.GioCuaCa;
import iuh.fit.se.eclinic.booking.repository.LichLamViecRepository.SoLuotCuaCa;
import iuh.fit.se.eclinic.booking.repository.LichSuCaLamViecRepository;
import iuh.fit.se.eclinic.booking.service.CauHinhService;
import iuh.fit.se.eclinic.booking.service.LichHenService;
import iuh.fit.se.eclinic.booking.service.LichLamViecService;
import iuh.fit.se.eclinic.booking.service.TaiKhoanService;
import iuh.fit.se.eclinic.booking.util.ChuanHoaTen;
import iuh.fit.se.eclinic.booking.util.KhoangNgay;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.catalog.BacSi;
import iuh.fit.se.eclinic.common.entity.scheduling.LichLamViec;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.exception.LoiKhongTimThay;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LichLamViecServiceImpl implements LichLamViecService {

    /** Dạng của mã phiếu khám (TokenNgauNhien.tao()): base64url 43 ký tự; chuỗi khác không chạm tới DB. */
    private static final Pattern DANG_MA_PHIEU_KHAM = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final LichLamViecRepository lichLamViecRepository;
    private final LichHenRepository lichHenRepository;
    private final TaiKhoanService taiKhoanService;
    private final LichLamViecMapper lichLamViecMapper;
    private final LichHenMapper lichHenMapper;
    private final LichHenService lichHenService;
    private final BacSiChiDocRepository bacSiChiDocRepository;
    private final LichSuCaLamViecRepository lichSuCaLamViecRepository;
    private final CauHinhService cauHinhService;
    private final CaKhamMapper caKhamMapper;
    private final LichSuCaMapper lichSuCaMapper;

    @Override
    public LichLamViec layTheoId(Long id) {
        return lichLamViecRepository.findById(id).orElseThrow(() -> new LoiKhongTimThay("LichLamViec", id));
    }

    @Override
    public List<LichLamViec> timTheoBacSi(Long bacSiId, LocalDate tuNgay, LocalDate denNgay) {
        return lichLamViecRepository.findByBacSiIdAndNgayLamViecBetweenOrderByNgayLamViecAscGioBatDauAsc(bacSiId,
                tuNgay, denNgay);
    }

    @Override
    public void kiemTraKhongTrungLich(Long bacSiId, Long phongKhamId, LocalDate ngayLamViec, LocalTime gioBatDau,
            LocalTime gioKetThuc, Long excludeLichLamViecId) {
        if (!gioKetThuc.isAfter(gioBatDau)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.gioKetThuc");
        }
        if (lichLamViecRepository.existsTrungCaCuaBacSi(bacSiId, ngayLamViec, gioBatDau, gioKetThuc,
                excludeLichLamViecId)) {
            throw new LoiNghiepVu(MaLoi.TRUNG_LICH_LAM_VIEC, "loi.TRUNG_LICH_LAM_VIEC.bacSi");
        }
        if (lichLamViecRepository.existsTrungCaCuaPhongKham(phongKhamId, ngayLamViec, gioBatDau, gioKetThuc,
                excludeLichLamViecId)) {
            throw new LoiNghiepVu(MaLoi.TRUNG_LICH_LAM_VIEC, "loi.TRUNG_LICH_LAM_VIEC.phongKham");
        }
    }

    @Override
    public List<CaLamViecResponse> lichCuaBacSi(Long idTaiKhoan, LocalDate tuNgay, LocalDate denNgay) {
        KhoangNgay.kiemTra(tuNgay, denNgay);
        // Bác sĩ lấy từ tài khoản đang đăng nhập, không nhận id bác sĩ từ request
        BacSi bacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoan);
        return kemSoLuot(lichLamViecRepository.timTrongKhoang(tuNgay, denNgay, null, bacSi.getId(), null), false);
    }

    @Override
    public List<CaLamViecResponse> lichToanVien(LocalDate tuNgay, LocalDate denNgay, Long idChuyenKhoa, Long idBacSi,
            Long idPhongKham) {
        KhoangNgay.kiemTra(tuNgay, denNgay);
        return kemSoLuot(lichLamViecRepository.timTrongKhoang(tuNgay, denNgay, idChuyenKhoa, idBacSi, idPhongKham),
                true);
    }

    @Override
    public TrangDuLieu<CaLamViecResponse> lichToanVienTheoTrang(LocalDate tuNgay, LocalDate denNgay,
            Long idChuyenKhoa, Long idBacSi, Long idPhongKham, int trang, int kichThuoc) {
        KhoangNgay.kiemTra(tuNgay, denNgay);
        // Pageable không sắp xếp: câu JPQL đã order by
        Page<LichLamViec> page = lichLamViecRepository.timTrangTrongKhoang(tuNgay, denNgay, idChuyenKhoa, idBacSi,
                idPhongKham, PageRequest.of(trang, kichThuoc));
        return new TrangDuLieu<>(kemSoLuot(page.getContent(), true), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Override
    public List<LichHenTrongCaResponse> lichHenCuaBacSiTheoNgay(Long idTaiKhoan, LocalDate ngay, Long idLichLamViec,
            Integer soThuTu, String tuKhoa) {
        BacSi bacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoan);
        LocalDate ngayXem = ngay == null ? LocalDate.now() : ngay;
        String tuKhoaGon = tuKhoa == null || tuKhoa.isBlank() ? null : ChuanHoaTen.khongDau(tuKhoa);
        // Lịch hẹn 1 ngày của 1 bác sĩ chỉ vài chục dòng: lọc trên danh sách đã tải, so tên không dấu như lúc đặt lịch
        return lichHenRepository
                .timCuaBacSiTrongKhoang(bacSi.getId(), ngayXem.atStartOfDay(), ngayXem.plusDays(1).atStartOfDay())
                .stream()
                .filter(lichHen -> idLichLamViec == null
                        || lichHen.getKhungGio().getLichLamViec().getId().equals(idLichLamViec))
                .filter(lichHen -> soThuTu == null || soThuTu.equals(lichHen.getSoThuTu()))
                .filter(lichHen -> tuKhoaGon == null || coTen(lichHen, tuKhoaGon))
                .map(lichHen -> lichHenMapper.toTrongCaResponse(lichHen, false))
                .toList();
    }

    /** Họ tên trong hồ sơ hoặc họ tên người đặt đã nhập chứa từ khoá (đã bỏ dấu). */
    private static boolean coTen(LichHen lichHen, String tuKhoaKhongDau) {
        return ChuanHoaTen.khongDau(lichHen.getHoSoBenhNhan().getHoTen()).contains(tuKhoaKhongDau)
                || (lichHen.getHoTenDaNhap() != null
                        && ChuanHoaTen.khongDau(lichHen.getHoTenDaNhap()).contains(tuKhoaKhongDau));
    }

    @Override
    public List<LichHenTrongCaResponse> lichHenCuaBacSiTrongKhoang(Long idTaiKhoan, LocalDate tuNgay,
            LocalDate denNgay) {
        KhoangNgay.kiemTra(tuNgay, denNgay);
        BacSi bacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoan);
        return lichHenRepository
                .timCuaBacSiTrongKhoang(bacSi.getId(), tuNgay.atStartOfDay(), denNgay.plusDays(1).atStartOfDay())
                .stream()
                .map(lichHen -> lichHenMapper.toTrongCaResponse(lichHen, false))
                .toList();
    }

    @Override
    public List<LichHenTrongCaResponse> lichHenCuaCa(Long idLichLamViec) {
        if (!lichLamViecRepository.existsById(idLichLamViec)) {
            throw new LoiKhongTimThay("LichLamViec", idLichLamViec);
        }
        return lichHenRepository.timTheoCa(idLichLamViec).stream()
                .map(lichHen -> lichHenMapper.toTrongCaResponse(lichHen, true))
                .toList();
    }

    @Override
    public LichHenTrongCaResponse traCuuLichHen(Long idTaiKhoanBacSi, String ma) {
        Long idBacSi = idTaiKhoanBacSi == null ? null : taiKhoanService.layBacSiDangHoatDong(idTaiKhoanBacSi).getId();
        return lichHenService.timTheoMa(ma, idBacSi)
                .filter(timThay -> idBacSi == null || timThay.getBacSi().getId().equals(idBacSi))
                .map(timThay -> lichHenMapper.toTrongCaResponse(timThay, idBacSi == null))
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.lichHenTheoMa"));
    }

    @Override
    public LichHenTrongCaResponse lichHenCuaToiCungBenhNhan(Long idTaiKhoanBacSi, String maPhieuKham) {
        Long idBacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoanBacSi).getId();
        String ma = maPhieuKham == null ? "" : maPhieuKham.trim();
        if (!DANG_MA_PHIEU_KHAM.matcher(ma).matches()) {
            throw khongCoLichHenCungBenhNhan();
        }
        // Collation của cột không phân biệt hoa thường: token phải khớp từng ký tự
        return lichHenRepository.timTheoMaPhieuKham(ma)
                .filter(lichHen -> lichHen.getMaTokenPhieuKham().equals(ma))
                .flatMap(lichHen -> lichHenService.chonLichHenCuaHoSo(lichHen.getHoSoBenhNhan().getId(), idBacSi))
                .map(lichHen -> lichHenMapper.toTrongCaResponse(lichHen, false))
                .orElseThrow(LichLamViecServiceImpl::khongCoLichHenCungBenhNhan);
    }

    /** Một lỗi chung cho mọi trường hợp: không cho biết phiếu khám có tồn tại hay không. */
    private static LoiNghiepVu khongCoLichHenCungBenhNhan() {
        return new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.lichHenTheoMa");
    }

    @Override
    public GioLamTheoTuanResponse gioLamTheoTuan(LocalDate tuNgay, LocalDate denNgay, Long idChuyenKhoa,
            Long idBacSi) {
        KhoangNgay.kiemTra(tuNgay, denNgay);
        LocalDate dauTuanDau = tuNgay.with(DayOfWeek.MONDAY);
        LocalDate cuoiTuanCuoi = denNgay.with(DayOfWeek.SUNDAY);
        List<GioCuaCa> cacCa = lichLamViecRepository.timGioCaHoatDong(dauTuanDau, cuoiTuanCuoi, idBacSi, idChuyenKhoa,
                null);

        // Bác sĩ đang công tác khớp bộ lọc (kể cả chưa có ca), rồi bác sĩ đã ngừng công tác mà còn ca trong khoảng
        List<BacSi> cacBacSi = new ArrayList<>(bacSiChiDocRepository.timDangCongTac(idChuyenKhoa, idBacSi));
        Set<Long> daCo = cacBacSi.stream().map(BacSi::getId).collect(Collectors.toSet());
        Set<Long> conThieu = cacCa.stream().map(GioCuaCa::getIdBacSi).filter(id -> !daCo.contains(id))
                .collect(Collectors.toSet());
        if (!conThieu.isEmpty()) {
            bacSiChiDocRepository.timTheoCacId(conThieu).stream()
                    .sorted(Comparator.comparing((BacSi bacSi) -> bacSi.getTaiKhoan().getHoTen()))
                    .forEach(cacBacSi::add);
        }

        // (bác sĩ, thứ Hai của tuần) -> [số ca, số phút]
        Map<Long, Map<LocalDate, long[]>> tong = new HashMap<>();
        for (GioCuaCa ca : cacCa) {
            long[] dem = tong.computeIfAbsent(ca.getIdBacSi(), id -> new HashMap<>())
                    .computeIfAbsent(ca.getNgay().with(DayOfWeek.MONDAY), ngay -> new long[2]);
            dem[0]++;
            dem[1] += Duration.between(ca.getGioBatDau(), ca.getGioKetThuc()).toMinutes();
        }
        long gioiHan = cauHinhService.hienTai().soPhutToiDaMoiTuan();
        NgonNgu ngonNgu = NgonNgu.hienTai();
        List<GioLamCuaBacSi> ketQua = cacBacSi.stream().map(bacSi -> {
            Map<LocalDate, long[]> theoTuan = tong.getOrDefault(bacSi.getId(), Map.of());
            List<Tuan> cacTuan = new ArrayList<>();
            for (LocalDate thuHai = dauTuanDau; thuHai.isBefore(cuoiTuanCuoi); thuHai = thuHai.plusWeeks(1)) {
                long[] dem = theoTuan.getOrDefault(thuHai, new long[2]);
                cacTuan.add(new Tuan(thuHai, thuHai.plusDays(6), (int) dem[0], dem[1], Math.max(0, gioiHan - dem[1])));
            }
            return new GioLamCuaBacSi(caKhamMapper.toBacSiTomTat(bacSi), bacSi.getChuyenKhoa().ten(ngonNgu), cacTuan);
        }).toList();
        return new GioLamTheoTuanResponse(gioiHan, ketQua);
    }

    @Override
    public List<LichSuCaResponse> lichSuCa(Long idLichLamViec) {
        if (!lichLamViecRepository.existsById(idLichLamViec)) {
            throw new LoiKhongTimThay("LichLamViec", idLichLamViec);
        }
        return lichSuCaMapper.toResponses(lichSuCaLamViecRepository.timTheoCa(idLichLamViec));
    }

    /**
     * Gắn số lượt khám cho từng ca bằng 1 câu query đếm cho mọi ca.
     *
     * @param kemEmail true chỉ cho lịch toàn viện của quản trị viên: kèm email đăng nhập của bác sĩ
     */
    private List<CaLamViecResponse> kemSoLuot(List<LichLamViec> cacCa, boolean kemEmail) {
        if (cacCa.isEmpty()) {
            return List.of();
        }
        Map<Long, SoLuotCuaCa> soLuotTheoCa = lichLamViecRepository
                .demLuotTheoCa(cacCa.stream().map(LichLamViec::getId).toList()).stream()
                .collect(Collectors.toMap(SoLuotCuaCa::getIdLichLamViec, Function.identity()));
        return cacCa.stream()
                .map(ca -> kemEmail ? lichLamViecMapper.toQuanTriResponse(ca, soLuotTheoCa.get(ca.getId()))
                        : lichLamViecMapper.toResponse(ca, soLuotTheoCa.get(ca.getId())))
                .toList();
    }

}
