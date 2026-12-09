package iuh.fit.se.eclinic.chatbot.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import iuh.fit.se.eclinic.chatbot.client.LuotChat;
import iuh.fit.se.eclinic.chatbot.client.MoHinhNgonNgu;
import iuh.fit.se.eclinic.chatbot.client.PhanHoiMoHinh;
import iuh.fit.se.eclinic.chatbot.client.PhanHoiMoHinh.GoiCongCu;
import iuh.fit.se.eclinic.chatbot.config.ChatbotProperties;
import iuh.fit.se.eclinic.chatbot.dto.response.GoiYResponse;
import iuh.fit.se.eclinic.chatbot.dto.response.PhienChatResponse;
import iuh.fit.se.eclinic.chatbot.dto.response.PhienChatTomTatResponse;
import iuh.fit.se.eclinic.chatbot.dto.response.TinNhanChatResponse;
import iuh.fit.se.eclinic.chatbot.dto.response.TraLoiResponse;
import iuh.fit.se.eclinic.chatbot.mapper.TinNhanChatMapper;
import iuh.fit.se.eclinic.chatbot.repository.ChuyenKhoaChiDocRepository;
import iuh.fit.se.eclinic.chatbot.repository.PhienChatRepository;
import iuh.fit.se.eclinic.chatbot.repository.PhienChatRepository.ChuPhien;
import iuh.fit.se.eclinic.chatbot.repository.TinNhanChatRepository;
import iuh.fit.se.eclinic.chatbot.service.ChatbotService;
import iuh.fit.se.eclinic.chatbot.service.GioiHanChatService;
import iuh.fit.se.eclinic.chatbot.service.KiemTraKhanCap;
import iuh.fit.se.eclinic.chatbot.service.LoiNhacHeThong;
import iuh.fit.se.eclinic.chatbot.service.NguoiHoi;
import iuh.fit.se.eclinic.chatbot.service.TraCuuPhongKham;
import iuh.fit.se.eclinic.common.entity.chatbot.PhienChat;
import iuh.fit.se.eclinic.common.entity.chatbot.TinNhanChat;
import iuh.fit.se.eclinic.common.entity.identity.TaiKhoan;
import iuh.fit.se.eclinic.common.enums.LoaiTinNhanChat;
import iuh.fit.se.eclinic.common.enums.NgonNgu;
import iuh.fit.se.eclinic.common.enums.NguoiGui;
import iuh.fit.se.eclinic.common.enums.VaiTro;
import iuh.fit.se.eclinic.common.exception.LoiNghiepVu;
import iuh.fit.se.eclinic.common.exception.MaLoi;
import iuh.fit.se.eclinic.common.security.NguoiDungHienTai;
import iuh.fit.se.eclinic.common.util.TokenNgauNhien;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Chuỗi xử lý 1 tin nhắn theo thứ tự cố định: chủ phiên, giới hạn, cấp cứu, mô hình, phạm vi, lưu. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatbotServiceImpl implements ChatbotService {

    private static final int SO_PHIEN_TOI_DA = 50;
    /** Số lời gọi công cụ được chạy trong 1 lượt mô hình xin tra cứu; lời gọi thừa nhận kết quả báo lỗi. */
    private static final int SO_TRA_CUU_MOI_LUOT = 4;
    /** Còn ít hơn chừng này thì không gọi mô hình nữa: không kịp trả lời trước khi gateway cắt. */
    private static final Duration THOI_GIAN_TOI_THIEU = Duration.ofSeconds(1);

    /** Câu trả lời của mô hình kèm gợi ý dựng từ các lần tra cứu của tin nhắn này (null khi không tra cứu được gì). */
    private record TraLoiMoHinh(String noiDung, GoiYResponse goiY, boolean canDongY) {
    }

    private final PhienChatRepository phienChatRepository;
    private final TinNhanChatRepository tinNhanChatRepository;
    private final TinNhanChatMapper tinNhanChatMapper;
    private final GioiHanChatService gioiHanChatService;
    private final KiemTraKhanCap kiemTraKhanCap;
    private final LoiNhacHeThong loiNhacHeThong;
    private final MoHinhNgonNgu moHinhNgonNgu;
    private final TraCuuPhongKham traCuuPhongKham;
    private final ChuyenKhoaChiDocRepository chuyenKhoaRepository;
    private final ChatbotProperties properties;
    private final MessageSource messageSource;
    private final TransactionTemplate transactionTemplate;
    private final EntityManager entityManager;

    @Override
    public PhienChatResponse moPhien(String diaChiIp) {
        Long idTaiKhoan = idTaiKhoanHienTai();
        gioiHanChatService.ghiNhanMoPhien(chuThe(idTaiKhoan, diaChiIp));
        String maKhach = idTaiKhoan == null ? TokenNgauNhien.tao() : null;
        String loiChao = cauCoDinh("chatbot.loiChao");

        return transactionTemplate.execute(trangThai -> {
            PhienChat phien = new PhienChat();
            if (idTaiKhoan != null) {
                phien.setTaiKhoan(entityManager.getReference(TaiKhoan.class, idTaiKhoan));
            } else {
                phien.setMaDinhDanhKhach(TokenNgauNhien.bam(maKhach));
            }
            phienChatRepository.save(phien);
            TinNhanChat chao = luu(phien, NguoiGui.CHATBOT, LoaiTinNhanChat.LOI_CHAO, loiChao);
            return new PhienChatResponse(phien.getId(), maKhach, phien.getThoiGianBatDau(),
                    List.of(tinNhanChatMapper.toResponse(chao)));
        });
    }

    @Override
    public TraLoiResponse guiTinNhan(Long idPhien, String maKhach, String noiDung, String diaChiIp) {
        NguoiHoi nguoiHoi = nguoiHoi(kiemTraChuPhien(idPhien, maKhach), diaChiIp);
        gioiHanChatService.ghiNhanTinNhan(chuThe(idTaiKhoanHienTai(), diaChiIp));
        String cauHoi = noiDung.strip();

        LoaiTinNhanChat loai;
        String traLoi;
        String goiY = null;
        if (kiemTraKhanCap.laKhanCap(cauHoi)) {
            loai = LoaiTinNhanChat.KHAN_CAP;
            traLoi = cauCoDinh("chatbot.khanCap");
        } else {
            TraLoiMoHinh cuaMoHinh = hoiMoHinh(idPhien, cauHoi, nguoiHoi);
            if (cuaMoHinh.canDongY()) {
                loai = LoaiTinNhanChat.CAN_DONG_Y;
                traLoi = cauCoDinh("chatbot.canDongY");
            } else if ((laNgoaiPhamVi(cuaMoHinh.noiDung()) || loiNhacHeThong.biLo(cuaMoHinh.noiDung()))
                    && khoaCauDuPhong(cuaMoHinh.goiY()) != null) {
                // Lịch đã đặt thật, khung đề xuất hay nút chọn ngày: không giấu thẻ sau câu từ chối, kẻo người dùng
                // gửi lại và đặt trùng, hoặc trả lời "đồng ý" mà không biết đồng ý gì
                loai = LoaiTinNhanChat.TRA_LOI;
                traLoi = cauCoDinh(khoaCauDuPhong(cuaMoHinh.goiY()));
                goiY = tinNhanChatMapper.ghiGoiY(cuaMoHinh.goiY());
            } else if (laNgoaiPhamVi(cuaMoHinh.noiDung()) || loiNhacHeThong.biLo(cuaMoHinh.noiDung())) {
                // Mô hình từ chối thì bỏ cả gợi ý; câu chép lại chỉ dẫn hệ thống cũng bị thay bằng câu từ chối
                loai = LoaiTinNhanChat.NGOAI_PHAM_VI;
                traLoi = cauCoDinh("chatbot.ngoaiPhamVi");
            } else {
                loai = LoaiTinNhanChat.TRA_LOI;
                traLoi = cuaMoHinh.noiDung().strip();
                goiY = tinNhanChatMapper.ghiGoiY(cuaMoHinh.goiY());
            }
        }

        String goiYDaGhi = goiY;
        return transactionTemplate.execute(trangThai -> {
            PhienChat phien = phienChatRepository.getReferenceById(idPhien);
            TinNhanChat hoi = luu(phien, NguoiGui.NGUOI_DUNG, LoaiTinNhanChat.CAU_HOI, cauHoi);
            TinNhanChat dap = luu(phien, NguoiGui.CHATBOT, loai, traLoi);
            dap.setGoiY(goiYDaGhi);
            return new TraLoiResponse(tinNhanChatMapper.toResponse(hoi), tinNhanChatMapper.toResponse(dap));
        });
    }

    /** Gọi mô hình tới khi nó trả lời: mỗi lần nó xin tra cứu thì chạy các hàm tra cứu rồi gọi lại kèm kết quả. */
    private TraLoiMoHinh hoiMoHinh(Long idPhien, String cauHoi, NguoiHoi nguoiHoi) {
        long hanChot = System.nanoTime() + properties.tongThoiGianCho().toNanos();
        NgonNgu ngonNgu = NgonNgu.hienTai();
        String loiNhac = loiNhacHeThong.soan(ngonNgu, chuyenKhoaRepository.findAllByOrderByIdAsc(), LocalDate.now(),
                nguoiHoi.duocTraCuuCaNhan());
        List<LuotChat> hoiThoai = hoiThoai(idPhien, cauHoi, nguoiHoi);

        GoiYResponse.ChuyenKhoa chuyenKhoa = null;
        GoiYResponse.ChuyenKhoa chuyenKhoaCuaLich = null;
        GoiYResponse.ChuyenKhoa chuyenKhoaCuaDatLich = null;
        List<GoiYResponse.BacSi> bacSi = List.of();
        List<GoiYResponse.LichKham> lichKham = List.of();
        List<GoiYResponse.LichHenCuaToi> lichHenCuaToi = null;
        List<GoiYResponse.LanKham> lanKham = null;
        GoiYResponse.LichHenCuaToi lichHenDaDat = null;
        GoiYResponse.ChonNgayKhac chonNgayKhac = null;
        GoiYResponse.DeXuatDatLai deXuatDatLai = null;
        boolean daGoiDatLich = false;
        boolean daNhacLai = false;
        int soTraCuu = 0;
        for (int lan = 1; lan <= properties.soLanGoiMoHinhToiDa(); lan++) {
            Duration conLai = Duration.ofNanos(hanChot - System.nanoTime());
            if (conLai.compareTo(THOI_GIAN_TOI_THIEU) < 0) {
                log.warn("Chatbot hết thời gian cho 1 tin nhắn sau {} lần gọi mô hình", lan - 1);
                TraLoiMoHinh duPhong = duPhong(lichHenCuaToi, lanKham, lichHenDaDat, chonNgayKhac, deXuatDatLai);
                if (duPhong != null) {
                    return duPhong;
                }
                throw new LoiNghiepVu(MaLoi.CHATBOT_KHONG_KHA_DUNG);
            }
            boolean lanCuoi = lan == properties.soLanGoiMoHinhToiDa();
            PhanHoiMoHinh phanHoi;
            try {
                gioiHanChatService.ghiNhanGoiMoHinh();
                phanHoi = moHinhNgonNgu.traLoi(loiNhac, hoiThoai, traCuuPhongKham.congCu(nguoiHoi), !lanCuoi,
                        conLai.compareTo(properties.thoiGianCho()) < 0 ? conLai : properties.thoiGianCho());
            } catch (RuntimeException ex) {
                // Đã đặt lịch thật (hay đã đề xuất / đã từ chối đặt) thì không trả 503: người dùng sẽ gửi lại và đặt
                // trùng, hoặc mất thẻ đề xuất
                TraLoiMoHinh duPhong = duPhong(lichHenCuaToi, lanKham, lichHenDaDat, chonNgayKhac, deXuatDatLai);
                if (duPhong != null) {
                    log.warn("Chatbot: mô hình lỗi sau khi đã gọi hàm đặt lịch, trả câu cố định ({})",
                            ex.getClass().getSimpleName());
                    return duPhong;
                }
                throw ex;
            }
            if (phanHoi.goiCongCu().isEmpty() || (lanCuoi && phanHoi.coNoiDung())) {
                // Bỏ dòng ghi chú hệ thống mô hình chép theo lịch sử (và mọi thứ sau nó)
                String noiDung = LoiNhacHeThong.boGhiChu(phanHoi.noiDung());
                boolean chiCoGhiChu = phanHoi.coNoiDung() && (noiDung == null || noiDung.isBlank());
                if (chiCoGhiChu && !lanCuoi && !daNhacLai) {
                    // Câu trả lời chỉ có ghi chú: hỏi lại 1 lần, không gửi lại câu hỏng để mô hình không lặp theo
                    daNhacLai = true;
                    log.info("Chatbot: câu trả lời chỉ có ghi chú, hỏi lại 1 lần");
                    hoiThoai.add(LuotChat.nguoiDung(LoiNhacHeThong.NHAC_TRA_LOI));
                    continue;
                }
                log.debug("Chatbot trả lời sau {} lần gọi mô hình, {} lần tra cứu", lan, soTraCuu);
                if (lichHenDaDat != null) {
                    return noiDung == null || noiDung.isBlank()
                            ? duPhong(lichHenCuaToi, lanKham, lichHenDaDat, chonNgayKhac, deXuatDatLai)
                            : new TraLoiMoHinh(noiDung, goiYDaDat(lichHenCuaToi, lanKham, lichHenDaDat), false);
                }
                GoiYResponse.ChuyenKhoa cuaGoiY = chuyenKhoaCuaDatLich != null ? chuyenKhoaCuaDatLich
                        : chuyenKhoa != null ? chuyenKhoa : chuyenKhoaCuaLich;
                boolean coGoiY = cuaGoiY != null || !bacSi.isEmpty() || !lichKham.isEmpty() || lichHenCuaToi != null
                        || lanKham != null || chonNgayKhac != null || deXuatDatLai != null;
                GoiYResponse goiY = coGoiY ? new GoiYResponse(cuaGoiY, bacSi, lichKham, lichHenCuaToi, lanKham, null,
                        chonNgayKhac, deXuatDatLai) : null;
                if (noiDung == null || noiDung.isBlank()) {
                    TraLoiMoHinh duPhong = duPhong(lichHenCuaToi, lanKham, null, chonNgayKhac, deXuatDatLai);
                    if (duPhong != null) {
                        return duPhong;
                    }
                    if (chiCoGhiChu && goiY != null) {
                        // Hỏi lại vẫn chỉ có ghi chú: giữ thẻ bác sĩ, khung giờ với câu cố định
                        return new TraLoiMoHinh(cauCoDinh("chatbot.xemGoiY"), goiY, false);
                    }
                    return new TraLoiMoHinh(phanHoi.noiDung(), goiY, false);
                }
                return new TraLoiMoHinh(noiDung, goiY, false);
            }
            if (lanCuoi) {
                break;
            }
            hoiThoai.add(LuotChat.xinTraCuu(phanHoi.tinNhanGoc()));
            int thuTu = 0;
            for (GoiCongCu goi : phanHoi.goiCongCu()) {
                // Mọi lời gọi đều phải có kết quả gửi lại, kể cả lời gọi thừa
                TraCuuPhongKham.KetQua ketQua;
                boolean laDatLich = TraCuuPhongKham.laDatLich(goi.ten());
                if (++thuTu > SO_TRA_CUU_MOI_LUOT) {
                    ketQua = traCuuPhongKham.thucHien(null, null, nguoiHoi);
                } else if (laDatLich && daGoiDatLich) {
                    // Tối đa 1 lần đặt lịch mỗi tin nhắn: lần thứ 2 không tới booking-service
                    ketQua = traCuuPhongKham.motLanDatMoiTinNhan();
                } else {
                    ketQua = traCuuPhongKham.thucHien(goi.ten(), goi.thamSo(), nguoiHoi);
                    daGoiDatLich |= laDatLich;
                }
                if (ketQua.canDongY()) {
                    // Chưa đọc gì của bệnh nhân; dừng hẳn, không gửi gì thêm cho mô hình
                    return new TraLoiMoHinh(null, null, true);
                }
                soTraCuu++;
                hoiThoai.add(LuotChat.ketQuaTraCuu(goi.id(), ketQua.choMoHinh()));
                // Gợi ý lấy kết quả cuối cùng của từng loại tra cứu
                if (ketQua.bacSi() != null) {
                    chuyenKhoa = ketQua.chuyenKhoa();
                    bacSi = ketQua.bacSi();
                }
                if (ketQua.lichKham() != null) {
                    chuyenKhoaCuaLich = ketQua.chuyenKhoa();
                    lichKham = ketQua.lichKham();
                }
                if (ketQua.lichHenCuaToi() != null) {
                    lichHenCuaToi = ketQua.lichHenCuaToi();
                }
                if (ketQua.lanKham() != null) {
                    lanKham = ketQua.lanKham();
                }
                if (ketQua.lichHenDaDat() != null) {
                    lichHenDaDat = ketQua.lichHenDaDat();
                } else if (TraCuuPhongKham.DAT_LICH_CHO_TOI.equals(goi.ten()) && ketQua.chuyenKhoa() != null) {
                    // Không đặt được: nút "đặt lịch chuyên khoa này" để người dùng tự chọn giờ
                    chuyenKhoaCuaDatLich = ketQua.chuyenKhoa();
                }
                if (ketQua.chonNgayKhac() != null) {
                    chonNgayKhac = ketQua.chonNgayKhac();
                }
                if (ketQua.deXuatDatLai() != null) {
                    deXuatDatLai = ketQua.deXuatDatLai();
                }
            }
        }
        log.warn("Chatbot: mô hình vẫn xin tra cứu sau {} lần gọi", properties.soLanGoiMoHinhToiDa());
        TraLoiMoHinh duPhong = duPhong(lichHenCuaToi, lanKham, lichHenDaDat, chonNgayKhac, deXuatDatLai);
        if (duPhong != null) {
            return duPhong;
        }
        throw new LoiNghiepVu(MaLoi.CHATBOT_KHONG_KHA_DUNG);
    }

    /**
     * Câu cố định kèm thẻ khi mô hình không trả lời được sau khi hàm đặt lịch đã chạy: đã đặt, đã đề xuất khung đặt lại,
     * hay không đặt (nút chọn ngày khác). null khi không có gì như vậy để giữ.
     */
    private TraLoiMoHinh duPhong(List<GoiYResponse.LichHenCuaToi> lichHenCuaToi, List<GoiYResponse.LanKham> lanKham,
            GoiYResponse.LichHenCuaToi lichHenDaDat, GoiYResponse.ChonNgayKhac chonNgayKhac,
            GoiYResponse.DeXuatDatLai deXuatDatLai) {
        if (lichHenDaDat != null) {
            return new TraLoiMoHinh(cauCoDinh("chatbot.daDatLich"), goiYDaDat(lichHenCuaToi, lanKham, lichHenDaDat),
                    false);
        }
        if (deXuatDatLai != null) {
            return new TraLoiMoHinh(cauCoDinh("chatbot.deXuatDatLai"),
                    new GoiYResponse(null, List.of(), List.of(), null, null, null, null, deXuatDatLai), false);
        }
        if (chonNgayKhac != null) {
            return new TraLoiMoHinh(cauCoDinh("chatbot.chonNgayKhac"),
                    new GoiYResponse(null, List.of(), List.of(), null, null, null, chonNgayKhac, null), false);
        }
        return null;
    }

    /** Sau khi đặt lịch chỉ còn thẻ lịch vừa đặt (và thẻ "của tôi" nếu có), bỏ thẻ bác sĩ, khung giờ, đề xuất. */
    private static GoiYResponse goiYDaDat(List<GoiYResponse.LichHenCuaToi> lichHenCuaToi,
            List<GoiYResponse.LanKham> lanKham, GoiYResponse.LichHenCuaToi lichHenDaDat) {
        return new GoiYResponse(null, List.of(), List.of(), lichHenCuaToi, lanKham, lichHenDaDat, null, null);
    }

    /** Khoá câu cố định thay cho câu bị gắn cờ mà vẫn phải giữ thẻ (cùng thứ tự như {@link #duPhong}); null = không. */
    private static String khoaCauDuPhong(GoiYResponse goiY) {
        if (goiY == null) {
            return null;
        }
        if (goiY.lichHenDaDat() != null) {
            return "chatbot.daDatLich";
        }
        if (goiY.deXuatDatLai() != null) {
            return "chatbot.deXuatDatLai";
        }
        return goiY.chonNgayKhac() != null ? "chatbot.chonNgayKhac" : null;
    }

    @Override
    public List<TinNhanChatResponse> lichSu(Long idPhien, String maKhach) {
        kiemTraChuPhien(idPhien, maKhach);
        return tinNhanChatRepository.findByPhienChatIdOrderByIdAsc(idPhien).stream()
                .map(tinNhanChatMapper::toResponse)
                .toList();
    }

    @Override
    public List<PhienChatTomTatResponse> phienCuaToi() {
        return phienChatRepository
                .findByTaiKhoanIdOrderByIdDesc(NguoiDungHienTai.layIdTaiKhoan(), Limit.of(SO_PHIEN_TOI_DA)).stream()
                .map(phien -> new PhienChatTomTatResponse(phien.getId(), phien.getThoiGianBatDau(),
                        phien.getDongYDuLieuLuc() != null))
                .toList();
    }

    @Override
    public void datDongY(Long idPhien, boolean dongY) {
        // Không gửi mã khách: phiên của khách ra 404, chỉ phiên của chính tài khoản mới đồng ý được
        kiemTraChuPhien(idPhien, null);
        transactionTemplate.executeWithoutResult(trangThai -> phienChatRepository.findById(idPhien)
                .ifPresent(phien -> phien.setDongYDuLieuLuc(dongY ? LocalDateTime.now() : null)));
    }

    /** Người đang chat có được tra cứu lịch hẹn của mình không: tính năng bật, JWT bệnh nhân, đúng chủ phiên. */
    private NguoiHoi nguoiHoi(ChuPhien chu, String diaChiIp) {
        boolean duoc = properties.traCuuCaNhan() && chu.idTaiKhoan() != null && NguoiDungHienTai.daDangNhap()
                && NguoiDungHienTai.layVaiTro() == VaiTro.BENH_NHAN
                && chu.idTaiKhoan().equals(NguoiDungHienTai.layIdTaiKhoan());
        return duoc ? new NguoiHoi(NguoiDungHienTai.layGiaTriToken(), true, chu.dongYDuLieuLuc() != null, diaChiIp)
                : NguoiHoi.KHONG_CO_DU_LIEU_CA_NHAN;
    }

    /** Phiên của tài khoản: người gọi phải đăng nhập bằng đúng tài khoản đó. */
    private ChuPhien kiemTraChuPhien(Long idPhien, String maKhach) {
        ChuPhien chu = phienChatRepository.timChuPhien(idPhien).orElseThrow(ChatbotServiceImpl::khongTimThayPhien);
        boolean laChu;
        if (chu.idTaiKhoan() != null) {
            laChu = chu.idTaiKhoan().equals(idTaiKhoanHienTai());
        } else {
            laChu = maKhach != null && !maKhach.isBlank() && chu.maDinhDanhKhach() != null
                    && MessageDigest.isEqual(TokenNgauNhien.bam(maKhach).getBytes(StandardCharsets.US_ASCII),
                            chu.maDinhDanhKhach().getBytes(StandardCharsets.US_ASCII));
        }
        if (!laChu) {
            throw khongTimThayPhien();
        }
        return chu;
    }

    private static LoiNghiepVu khongTimThayPhien() {
        return new LoiNghiepVu(MaLoi.KHONG_TIM_THAY, "loi.KHONG_TIM_THAY.phienChat");
    }

    /** Các cặp hỏi - đáp gần nhất của CHÍNH phiên này rồi tới câu hỏi mới. */
    private List<LuotChat> hoiThoai(Long idPhien, String cauHoi, NguoiHoi nguoiHoi) {
        List<TinNhanChat> ganNhat = new ArrayList<>(
                tinNhanChatRepository.findByPhienChatIdOrderByIdDesc(idPhien, Limit.of(properties.soTinNhanLichSu())));
        Collections.reverse(ganNhat);
        List<LuotChat> hoiThoai = new ArrayList<>();
        for (int i = 0; i + 1 < ganNhat.size(); i++) {
            TinNhanChat hoi = ganNhat.get(i);
            TinNhanChat dap = ganNhat.get(i + 1);
            if (hoi.getNguoiGui() != NguoiGui.NGUOI_DUNG || dap.getNguoiGui() != NguoiGui.CHATBOT) {
                continue;
            }
            if (dap.getLoai() == LoaiTinNhanChat.TRA_LOI) {
                GoiYResponse goiY = tinNhanChatMapper.docGoiY(dap);
                if (goiY == null || !goiY.coDuLieuCaNhan() || nguoiHoi.duocDoc()) {
                    hoiThoai.add(LuotChat.nguoiDung(hoi.getNoiDung()));
                    hoiThoai.add(LuotChat.chatbot(dap.getNoiDung() + ghiChuDaHien(goiY)));
                }
            } else if (dap.getLoai() == LoaiTinNhanChat.NGOAI_PHAM_VI) {
                hoiThoai.add(LuotChat.nguoiDung(hoi.getNoiDung()));
                hoiThoai.add(LuotChat.chatbot(LoiNhacHeThong.DANH_DAU_NGOAI_PHAM_VI));
            }
            i++;
        }
        hoiThoai.add(LuotChat.nguoiDung(cauHoi));
        return hoiThoai;
    }

    /** Ghi chú cho mô hình về chuyên khoa, bác sĩ đã hiện trong câu trả lời cũ, để hỏi tiếp không phải hỏi lại. */
    private static String ghiChuDaHien(GoiYResponse goiY) {
        if (goiY == null) {
            return "";
        }
        StringBuilder ghiChu = new StringBuilder("\n").append(LoiNhacHeThong.GHI_CHU_DA_HIEN);
        if (goiY.chuyenKhoa() != null) {
            ghiChu.append(" specialty id ").append(goiY.chuyenKhoa().id()).append(' ').append(goiY.chuyenKhoa().ten())
                    .append(';');
        }
        if (goiY.bacSi() != null && !goiY.bacSi().isEmpty()) {
            ghiChu.append(" doctors:");
            for (GoiYResponse.BacSi bacSi : goiY.bacSi()) {
                ghiChu.append(" id ").append(bacSi.id()).append(' ').append(bacSi.hoTen()).append(',');
            }
            ghiChu.setCharAt(ghiChu.length() - 1, ';');
        }
        if (goiY.lichKham() != null && !goiY.lichKham().isEmpty()) {
            GoiYResponse.LichKham dau = goiY.lichKham().get(0);
            ghiChu.append(" schedule shown for doctor id ").append(dau.idBacSi()).append(' ').append(dau.hoTenBacSi())
                    .append(" from ").append(dau.ngay()).append(';');
        }
        if (goiY.lichHenCuaToi() != null) {
            ghiChu.append(" the user's own upcoming appointments were shown as cards;");
        }
        if (goiY.lanKham() != null) {
            ghiChu.append(" the user's own finished visits were shown as cards;");
        }
        GoiYResponse.LichHenCuaToi daDat = goiY.lichHenDaDat();
        if (daDat != null) {
            ghiChu.append(" an appointment was booked for the user on ").append(daDat.ngay()).append(' ')
                    .append(gio(daDat.gioBatDauKhung())).append(" with ")
                    .append(daDat.hoTenBacSi() == null ? "a doctor assigned by the clinic" : daDat.hoTenBacSi())
                    .append(" (its card was shown with that answer; it exists, do not book it again);");
        }
        GoiYResponse.DeXuatDatLai deXuat = goiY.deXuatDatLai();
        if (deXuat != null) {
            String gioDeXuat = gio(deXuat.gioBatDauKhung());
            ghiChu.append(" a rebook of missed appointment ").append(deXuat.maTraCuu())
                    .append(" was proposed and NOT booked: doctor id ").append(deXuat.idBacSi()).append(' ')
                    .append(deXuat.hoTenBacSi()).append(" on ").append(deXuat.ngay()).append(' ').append(gioDeXuat)
                    .append("; if the user agrees call ").append(TraCuuPhongKham.DAT_LICH_THEO_MA)
                    .append(" with maTraCuu ").append(deXuat.maTraCuu()).append(", ngay ").append(deXuat.ngay())
                    .append(", gio ").append(gioDeXuat).append(", xacNhan yes;");
        }
        if (goiY.chonNgayKhac() != null) {
            ghiChu.append(" nothing was booked for ").append(goiY.chonNgayKhac().maTraCuu())
                    .append("; a button to pick another date on the booking page was shown;");
        }
        return ghiChu.toString();
    }

    /** "2026-10-14T08:00:00" -> "08:00"; sai dạng thì giữ nguyên. */
    private static String gio(String gioIso) {
        return gioIso != null && gioIso.length() >= 16 && gioIso.charAt(10) == 'T' ? gioIso.substring(11, 16) : gioIso;
    }

    /** Mô hình có thể viết thêm chữ quanh dấu hiệu hoặc bỏ ngoặc vuông: có tên dấu hiệu là đủ. */
    private static boolean laNgoaiPhamVi(String traLoi) {
        if (traLoi == null) {
            return false;
        }
        String ten = LoiNhacHeThong.DANH_DAU_NGOAI_PHAM_VI.substring(1,
                LoiNhacHeThong.DANH_DAU_NGOAI_PHAM_VI.length() - 1);
        return traLoi.toUpperCase(Locale.ROOT).contains(ten);
    }

    private TinNhanChat luu(PhienChat phien, NguoiGui nguoiGui, LoaiTinNhanChat loai, String noiDung) {
        TinNhanChat tinNhan = new TinNhanChat();
        tinNhan.setPhienChat(phien);
        tinNhan.setNguoiGui(nguoiGui);
        tinNhan.setLoai(loai);
        tinNhan.setNoiDung(noiDung);
        return tinNhanChatRepository.save(tinNhan);
    }

    /** Câu do server viết (chào, từ chối, cấp cứu) theo ngôn ngữ của request; lưu lại đúng câu đã trả. */
    private String cauCoDinh(String khoa) {
        return messageSource.getMessage(khoa, null, NgonNgu.hienTai().locale());
    }

    private static Long idTaiKhoanHienTai() {
        return NguoiDungHienTai.daDangNhap() ? NguoiDungHienTai.layIdTaiKhoan() : null;
    }

    /** Người bị đếm giới hạn: tài khoản khi đã đăng nhập, địa chỉ IP khi là khách. */
    private static String chuThe(Long idTaiKhoan, String diaChiIp) {
        return idTaiKhoan != null ? "tk:" + idTaiKhoan : "ip:" + diaChiIp;
    }

}
