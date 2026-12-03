package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.request.BenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.request.NguoiGiamHoRequest;
import iuh.fit.se.eclinic.booking.dto.request.SuaHoSoBenhNhanRequest;
import iuh.fit.se.eclinic.booking.dto.response.HoSoKhamResponse;
import iuh.fit.se.eclinic.booking.event.DaDatLichChoNguoiThanEvent;
import iuh.fit.se.eclinic.booking.mapper.CaKhamMapper;
import iuh.fit.se.eclinic.booking.mapper.KetQuaKhamMapper;
import iuh.fit.se.eclinic.booking.mapper.LichHenMapper;
import iuh.fit.se.eclinic.booking.repository.GopHoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhAnChiDocRepository;
import iuh.fit.se.eclinic.booking.repository.HoSoBenhNhanRepository;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.service.HoSoKhamService;
import iuh.fit.se.eclinic.booking.service.KetQuaSuaBenhNhan;
import iuh.fit.se.eclinic.booking.service.KetQuaSuaHoSo;
import iuh.fit.se.eclinic.booking.service.LichHenService;
import iuh.fit.se.eclinic.booking.service.QuanLyHoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.TaiKhoanService;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.booking.NguoiGiamHo;
import iuh.fit.se.eclinic.common.entity.medical.HoSoBenhAn;
import iuh.fit.se.eclinic.common.enums.LoaiNguoiThucHien;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.enums.TrangThaiGopHoSo;
import iuh.fit.se.eclinic.common.enums.TrangThaiLienKet;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.util.DinhDanhKhiKham;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HoSoKhamServiceImpl implements HoSoKhamService {

    private final TaiKhoanService taiKhoanService;
    private final LichHenService lichHenService;
    private final LichHenRepository lichHenRepository;
    private final HoSoBenhAnChiDocRepository hoSoBenhAnChiDocRepository;
    private final QuanLyHoSoBenhNhanService quanLyHoSoBenhNhanService;
    private final GopHoSoBenhNhanRepository gopHoSoBenhNhanRepository;
    private final HoSoBenhNhanRepository hoSoBenhNhanRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final LichHenMapper lichHenMapper;
    private final CaKhamMapper caKhamMapper;
    private final KetQuaKhamMapper ketQuaKhamMapper;

    @Override
    public HoSoKhamResponse theoLichHen(Long idTaiKhoanBacSi, Long idLichHen) {
        return toResponse(layCuaBacSi(idTaiKhoanBacSi, lichHenRepository.timTheoIdKemChiTiet(idLichHen)));
    }

    @Override
    public HoSoKhamResponse theoMa(Long idTaiKhoanBacSi, String ma) {
        Long idBacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoanBacSi).getId();
        return toResponse(layCuaBacSi(idTaiKhoanBacSi, lichHenService.timTheoMa(ma, idBacSi)));
    }

    @Override
    @Transactional
    public KetQuaSuaBenhNhan suaBenhNhan(Long idTaiKhoanBacSi, Long idLichHen, SuaHoSoBenhNhanRequest request) {
        LichHen lichHen = layCuaBacSi(idTaiKhoanBacSi, lichHenRepository.timTheoIdKemChiTiet(idLichHen));
        String cccdGiamHo = HoSoBenhNhanForm.rongThanhNull(request.cccdGiamHo());
        if (cccdGiamHo != null
                && (lichHen.getNguoiGiamHo() == null || lichHen.getNguoiGiamHo().getHoTen() == null)) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.khongCoNguoiGiamHo");
        }
        KetQuaSuaHoSo ketQua = quanLyHoSoBenhNhanService.sua(lichHen.getHoSoBenhNhan().getId(), request,
                idTaiKhoanBacSi, LoaiNguoiThucHien.BAC_SI, idLichHen);
        if (cccdGiamHo != null) {
            // CCCD người giám hộ thuộc lượt khám này, không vào hồ sơ: trẻ không bao giờ bị gộp theo CCCD người giám hộ
            lichHenRepository.ghiCccdGiamHo(idLichHen, cccdGiamHo);
        }
        // Đọc lại: gộp hồ sơ và câu UPDATE CCCD người giám hộ đã xoá persistence context
        LichHen docLai = layCuaBacSi(idTaiKhoanBacSi, lichHenRepository.timTheoIdKemChiTiet(idLichHen));
        if (cccdGiamHo != null) {
            luuTreChoTaiKhoanGiamHo(docLai, cccdGiamHo);
        }
        return new KetQuaSuaBenhNhan(toResponse(docLai), ketQua.ketQuaGop());
    }

    /**
     * CCCD người giám hộ thuộc 1 hồ sơ khác đã liên kết tài khoản: trẻ thành người thân đã lưu của tài khoản đó. Đi qua
     * đúng đường lưu người thân của đặt lịch ({@link DaDatLichChoNguoiThanEvent}): sau commit, transaction riêng, lỗi chỉ
     * ghi log nên không làm hỏng lần lưu của bác sĩ; tài khoản đã lưu trẻ thì cập nhật dòng cũ, không thêm dòng. Không
     * hồ sơ nào bị sửa: CCCD người giám hộ không vào hồ sơ trẻ hay hồ sơ nào khác và không kéo theo gộp hồ sơ.
     */
    private void luuTreChoTaiKhoanGiamHo(LichHen lichHen, String cccdGiamHo) {
        HoSoBenhNhan hoSoTre = lichHen.getHoSoBenhNhan();
        NguoiGiamHo giamHo = lichHen.getNguoiGiamHo();
        if (hoSoTre.getNgaySinh() == null) {
            return; // nguoi_than_da_luu.ngay_sinh NOT NULL
        }
        hoSoBenhNhanRepository.findByCccd(cccdGiamHo)
                .filter(hoSoGiamHo -> !hoSoGiamHo.getId().equals(hoSoTre.getId()))
                .filter(hoSoGiamHo -> hoSoGiamHo.getTaiKhoan() != null
                        && hoSoGiamHo.getTrangThaiLienKet() == TrangThaiLienKet.DA_LIEN_KET)
                .map(hoSoGiamHo -> hoSoGiamHo.getTaiKhoan().getId())
                .filter(idTaiKhoan -> hoSoTre.getTaiKhoan() == null || !hoSoTre.getTaiKhoan().getId().equals(idTaiKhoan))
                .ifPresent(idTaiKhoan -> eventPublisher.publishEvent(new DaDatLichChoNguoiThanEvent(idTaiKhoan,
                        hoSoTre.getId(),
                        new BenhNhanRequest(hoSoTre.getHoTen(), hoSoTre.getNgaySinh(), hoSoTre.getGioiTinh(),
                                hoSoTre.getSoDienThoai(), lichHen.getEmailLienHe(), null, hoSoTre.getDiaChi()),
                        new NguoiGiamHoRequest(giamHo.getHoTen(), giamHo.getQuanHe(), giamHo.getSoDienThoai(),
                                giamHo.getNgaySinh()))));
    }

    @Override
    @Transactional
    public void daDoiChieu(Long idTaiKhoanBacSi, Long idLichHen) {
        layCuaBacSi(idTaiKhoanBacSi, lichHenRepository.timTheoIdKemChiTiet(idLichHen)).setCanDoiChieu(false);
    }

    /** Lịch hẹn không có và lịch hẹn của bác sĩ khác trả cùng 1 lỗi: không lộ lịch hẹn nào tồn tại. */
    private LichHen layCuaBacSi(Long idTaiKhoanBacSi, Optional<LichHen> lichHen) {
        Long idBacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoanBacSi).getId();
        return lichHen
                .filter(timThay -> timThay.getBacSi().getId().equals(idBacSi))
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.lichHen"));
    }

    private HoSoKhamResponse toResponse(LichHen lichHen) {
        HoSoBenhNhan hoSo = lichHen.getHoSoBenhNhan();
        LocalDateTime gioKham = lichHen.getKhungGio().getGioBatDau();
        List<LichHen> truoc = lichHenRepository.timCuaHoSoTruoc(hoSo.getId(), gioKham);
        // Bệnh án của lịch hẹn đang mở và của các lần khám trước, trong 1 câu query
        List<Long> cacLichHen = Stream.concat(Stream.of(lichHen), truoc.stream()).map(LichHen::getId).toList();
        Map<Long, HoSoBenhAn> benhAnTheoLichHen = hoSoBenhAnChiDocRepository.timTheoLichHenKemDonThuoc(cacLichHen)
                .stream()
                .collect(Collectors.toMap(benhAn -> benhAn.getLichHen().getId(), Function.identity()));
        LocalDate ngaySinh = hoSo.getNgaySinh();
        Integer tuoi = ngaySinh == null ? null : Period.between(ngaySinh, gioKham.toLocalDate()).getYears();
        boolean choGopHoSo = gopHoSoBenhNhanRepository.coYeuCauCuaNhanVien(hoSo.getId(), TrangThaiGopHoSo.CHO_DUYET);
        return new HoSoKhamResponse(lichHenMapper.toTrongCaResponse(lichHen, false),
                new HoSoKhamResponse.HoSoBenhNhan(hoSo.getId(), hoSo.getCccd(), hoSo.getHoTen(), ngaySinh, tuoi,
                        hoSo.getGioiTinh(), hoSo.getSoDienThoai(), hoSo.getDiaChi(), hoSo.getSoBaoHiemYTe(),
                        hoSo.getTienSuBenhLy(), hoSo.getTaiKhoan() != null, hoSo.getMaNguoiBenh()),
                ketQuaKhamMapper.toResponseChoBacSi(benhAnTheoLichHen.get(lichHen.getId())),
                truoc.stream().map(lan -> toLanKham(lan, benhAnTheoLichHen.get(lan.getId()))).toList(),
                lichHen.isCoBaoHiemYTe(), lichHen.getNguoiGiamHo() == null ? null : lichHen.getNguoiGiamHo().getCccd(),
                choGopHoSo, DinhDanhKhiKham.conThieu(lichHen, choGopHoSo));
    }

    private HoSoKhamResponse.LanKham toLanKham(LichHen lichHen, HoSoBenhAn benhAn) {
        LocalDateTime gioKham = lichHen.getKhungGio().getGioBatDau();
        return new HoSoKhamResponse.LanKham(lichHen.getId(), lichHen.getMaTraCuu(), gioKham.toLocalDate(), gioKham,
                caKhamMapper.toBacSiTomTat(lichHen.getBacSi()),
                lichHen.getBacSi().getChuyenKhoa().ten(NgonNgu.hienTai()),
                lichHen.getTrangThai(), lichHen.getLyDoKham(), ketQuaKhamMapper.toResponseChoBacSi(benhAn));
    }

}
