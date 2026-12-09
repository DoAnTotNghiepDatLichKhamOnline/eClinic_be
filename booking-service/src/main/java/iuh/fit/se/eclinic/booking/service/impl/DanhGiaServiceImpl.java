package iuh.fit.se.eclinic.booking.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import iuh.fit.se.eclinic.booking.dto.request.BoLocDanhGiaQuanTri;
import iuh.fit.se.eclinic.booking.dto.request.DanhGiaRequest;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaCuaBacSiResponse;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaCuaToiResponse;
import iuh.fit.se.eclinic.booking.dto.response.DanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.TongQuanDanhGiaQuanTriResponse;
import iuh.fit.se.eclinic.booking.dto.response.TongQuanDanhGiaResponse;
import iuh.fit.se.eclinic.booking.mapper.DanhGiaMapper;
import iuh.fit.se.eclinic.booking.repository.DanhGiaRepository;
import iuh.fit.se.eclinic.booking.repository.DanhGiaRepository.SoDanhGiaTheoNhom;
import iuh.fit.se.eclinic.booking.repository.DanhGiaRepository.SoDanhGiaTheoSao;
import iuh.fit.se.eclinic.booking.repository.LichHenRepository;
import iuh.fit.se.eclinic.booking.service.CauHinhService;
import iuh.fit.se.eclinic.booking.service.DanhGiaService;
import iuh.fit.se.eclinic.booking.service.HoSoBenhNhanService;
import iuh.fit.se.eclinic.booking.service.TaiKhoanService;
import iuh.fit.se.eclinic.common.dto.TrangDuLieu;
import iuh.fit.se.eclinic.common.entity.booking.DanhGia;
import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.enums.TrangThaiLichHen;
import iuh.fit.se.eclinic.common.enums.TrangThaiTheoDoiDanhGia;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.util.DiemDanhGia;
import iuh.fit.se.eclinic.common.util.MauTimKiem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DanhGiaServiceImpl implements DanhGiaService {

    /** Đánh giá từ mức sao này trở xuống là đánh giá thấp. */
    private static final int SO_SAO_THAP = 2;

    private static final List<Integer> MOI_MUC_SAO = List.of(1, 2, 3, 4, 5);

    private final DanhGiaRepository danhGiaRepository;
    private final LichHenRepository lichHenRepository;
    private final HoSoBenhNhanService hoSoBenhNhanService;
    private final TaiKhoanService taiKhoanService;
    private final DanhGiaMapper danhGiaMapper;
    private final CauHinhService cauHinhService;

    @Override
    @Transactional
    public DanhGiaCuaToiResponse gui(Long idTaiKhoan, String maPhieuKham, DanhGiaRequest request) {
        taiKhoanService.layBenhNhanDangHoatDong(idTaiKhoan);
        LichHen lichHen = lichHenDuocDanhGia(idTaiKhoan, maPhieuKham);
        if (lichHen.getTrangThai() != TrangThaiLichHen.DA_HOAN_THANH) {
            throw new LoiNghiepVu(MaLoi.LICH_HEN_CHUA_KHAM_XONG);
        }
        // Chỉ ghi khi lịch hẹn chưa có đánh giá: 2 request gửi cùng lúc thì request sau không ghi được dòng nào
        if (danhGiaRepository.gui(lichHen.getId(), request.soSao(), rongThanhNull(request.nhanXet()), idTaiKhoan,
                LocalDateTime.now()) == 0) {
            throw new LoiNghiepVu(MaLoi.DA_DANH_GIA);
        }
        log.info("Tài khoản id={} đánh giá lịch hẹn id={}: {} sao", idTaiKhoan, lichHen.getId(), request.soSao());
        return danhGiaMapper.toCuaToi(docLai(lichHen.getId()));
    }

    @Override
    @Transactional
    public DanhGiaCuaToiResponse sua(Long idTaiKhoan, String maPhieuKham, DanhGiaRequest request) {
        taiKhoanService.layBenhNhanDangHoatDong(idTaiKhoan);
        LichHen lichHen = lichHenDuocDanhGia(idTaiKhoan, maPhieuKham);
        DanhGia danhGia = danhGiaRepository.findByLichHenId(lichHen.getId())
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.danhGia"));
        int soNgayDuocSua = cauHinhService.hienTai().soNgayDuocSuaDanhGia();
        if (LocalDateTime.now().isAfter(danhGia.getNgayTao().plusDays(soNgayDuocSua))) {
            throw new LoiNghiepVu(MaLoi.HET_HAN_SUA_DANH_GIA);
        }
        danhGiaRepository.sua(lichHen.getId(), request.soSao(), rongThanhNull(request.nhanXet()), LocalDateTime.now());
        log.info("Tài khoản id={} sửa đánh giá của lịch hẹn id={}: {} sao", idTaiKhoan, lichHen.getId(),
                request.soSao());
        return danhGiaMapper.toCuaToi(docLai(lichHen.getId()));
    }

    @Override
    public TongQuanDanhGiaResponse tongQuanCuaBacSi(Long idTaiKhoanBacSi) {
        Long idBacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoanBacSi).getId();
        Map<Integer, Long> theoSao = new TreeMap<>();
        for (SoDanhGiaTheoSao muc : danhGiaRepository.demTheoSao(idBacSi)) {
            theoSao.put(muc.getSoSao(), muc.getSoLuong());
        }
        ThongKeSao thongKe = thongKe(theoSao);
        return new TongQuanDanhGiaResponse(thongKe.diemTrungBinh(), thongKe.soDanhGia(), thongKe.phanBo());
    }

    @Override
    public TrangDuLieu<DanhGiaCuaBacSiResponse> cuaBacSi(Long idTaiKhoanBacSi, int trang, int kichThuoc) {
        Long idBacSi = taiKhoanService.layBacSiDangHoatDong(idTaiKhoanBacSi).getId();
        return TrangDuLieu.tu(danhGiaRepository.timCuaBacSi(idBacSi, PageRequest.of(trang, kichThuoc))
                .map(danhGiaMapper::toCuaBacSi));
    }

    @Override
    public TrangDuLieu<DanhGiaQuanTriResponse> choQuanTri(BoLocDanhGiaQuanTri boLoc, List<Integer> soSao, int trang,
            int kichThuoc) {
        Loc loc = chuanHoa(boLoc);
        List<Integer> cacSao = soSao == null || soSao.isEmpty() ? MOI_MUC_SAO : soSao;
        return TrangDuLieu.tu(danhGiaRepository.timChoQuanTri(boLoc.idBacSi(), boLoc.idChuyenKhoa(), loc.tu(),
                loc.den(), loc.mau(), boLoc.daAn(), boLoc.trangThaiTheoDoi(), theoDoiMacDinh(boLoc), cacSao,
                PageRequest.of(trang, kichThuoc)).map(danhGiaMapper::toQuanTri));
    }

    @Override
    public TongQuanDanhGiaQuanTriResponse tongQuanChoQuanTri(BoLocDanhGiaQuanTri boLoc) {
        Loc loc = chuanHoa(boLoc);
        Map<Integer, Long> theoSao = new TreeMap<>();
        long soDaAn = 0;
        long soChuaXuLy = 0;
        for (SoDanhGiaTheoNhom nhom : danhGiaRepository.demTheoNhomChoQuanTri(boLoc.idBacSi(), boLoc.idChuyenKhoa(),
                loc.tu(), loc.den(), loc.mau(), boLoc.daAn(), boLoc.trangThaiTheoDoi(), theoDoiMacDinh(boLoc))) {
            theoSao.merge(nhom.getSoSao(), nhom.getSoLuong(), Long::sum);
            if (nhom.getDaAn()) {
                soDaAn += nhom.getSoLuong();
            }
            if (nhom.getSoSao() <= SO_SAO_THAP && (nhom.getTrangThaiTheoDoi() == null
                    || nhom.getTrangThaiTheoDoi() == TrangThaiTheoDoiDanhGia.CHUA_XU_LY)) {
                soChuaXuLy += nhom.getSoLuong();
            }
        }
        ThongKeSao thongKe = thongKe(theoSao);
        long soDanhGiaThap = 0;
        for (int sao = 1; sao <= SO_SAO_THAP; sao++) {
            soDanhGiaThap += thongKe.phanBo().get(sao);
        }
        return new TongQuanDanhGiaQuanTriResponse(thongKe.diemTrungBinh(), thongKe.soDanhGia(), thongKe.phanBo(),
                soDanhGiaThap, soDaAn, soChuaXuLy);
    }

    /** Lọc CHUA_XU_LY thì tính cả đánh giá chưa ai cập nhật theo dõi (trạng thái NULL). */
    private static boolean theoDoiMacDinh(BoLocDanhGiaQuanTri boLoc) {
        return boLoc.trangThaiTheoDoi() == TrangThaiTheoDoiDanhGia.CHUA_XU_LY;
    }

    /** Bộ lọc đã chuẩn hoá cho câu truy vấn: ngày gửi trong [tu, den), mẫu LIKE; null = không lọc. */
    private record Loc(LocalDateTime tu, LocalDateTime den, String mau) {
    }

    private static Loc chuanHoa(BoLocDanhGiaQuanTri boLoc) {
        if (boLoc.tuNgay() != null && boLoc.denNgay() != null && boLoc.denNgay().isBefore(boLoc.tuNgay())) {
            throw new LoiNghiepVu(MaLoi.DU_LIEU_KHONG_HOP_LE, "loi.DU_LIEU_KHONG_HOP_LE.khoangNgay");
        }
        return new Loc(boLoc.tuNgay() == null ? null : boLoc.tuNgay().atStartOfDay(),
                boLoc.denNgay() == null ? null : boLoc.denNgay().plusDays(1).atStartOfDay(),
                MauTimKiem.chua(boLoc.tuKhoa()));
    }

    /** Điểm trung bình (làm tròn, null nếu chưa có đánh giá), số đánh giá và phân bố đủ 5 mức sao 1..5. */
    private record ThongKeSao(Double diemTrungBinh, long soDanhGia, Map<Integer, Long> phanBo) {
    }

    /** {@code theoSao}: số đánh giá theo mức sao; mức không có đánh giá nào có thể không có khoá. */
    private static ThongKeSao thongKe(Map<Integer, Long> theoSao) {
        Map<Integer, Long> phanBo = new TreeMap<>();
        for (int sao = 1; sao <= 5; sao++) {
            phanBo.put(sao, 0L);
        }
        long soDanhGia = 0;
        long tongSao = 0;
        for (Map.Entry<Integer, Long> muc : theoSao.entrySet()) {
            phanBo.put(muc.getKey(), muc.getValue());
            soDanhGia += muc.getValue();
            tongSao += muc.getKey() * muc.getValue();
        }
        return new ThongKeSao(soDanhGia == 0 ? null : DiemDanhGia.lamTron((double) tongSao / soDanhGia), soDanhGia,
                phanBo);
    }

    /** Lịch hẹn tài khoản nhìn thấy và được xem kết quả khám. */
    private LichHen lichHenDuocDanhGia(Long idTaiKhoan, String maPhieuKham) {
        HoSoBenhNhan hoSoCuaToi = hoSoBenhNhanService.timDaLienKetCuaTaiKhoan(idTaiKhoan).orElse(null);
        Long idHoSoCuaToi = hoSoCuaToi == null ? null : hoSoCuaToi.getId();
        LichHen lichHen = lichHenRepository
                .timCuaTaiKhoanTheoMaPhieuKham(idTaiKhoan, idHoSoCuaToi,
                        hoSoCuaToi == null ? null : hoSoCuaToi.getCccd(), maPhieuKham)
                // Cột mã không phân biệt hoa thường: so lại chính xác
                .filter(l -> l.getMaTokenPhieuKham().equals(maPhieuKham))
                .orElseThrow(() -> new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.lichHen"));
        boolean laNguoiKham = lichHen.getHoSoBenhNhan().getId().equals(idHoSoCuaToi);
        boolean laNguoiDat = lichHen.getTaiKhoanDat() != null && lichHen.getTaiKhoanDat().getId().equals(idTaiKhoan);
        if (!laNguoiKham && !laNguoiDat) {
            throw new LoiNghiepVu(MaLoi.KHONG_CO_QUYEN, "loi.KHONG_CO_QUYEN.danhGia");
        }
        return lichHen;
    }

    /** Đánh giá vừa ghi bằng câu UPDATE (persistence context đã được xoá sau câu đó). */
    private DanhGia docLai(Long idLichHen) {
        return danhGiaRepository.findByLichHenId(idLichHen).orElseThrow();
    }

    private static String rongThanhNull(String chuoi) {
        return chuoi == null || chuoi.isBlank() ? null : chuoi.trim();
    }
}
