package iuh.fit.se.eclinic.common.util;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

import iuh.fit.se.eclinic.common.entity.booking.HoSoBenhNhan;
import iuh.fit.se.eclinic.common.entity.booking.LichHen;
import iuh.fit.se.eclinic.common.entity.booking.NguoiGiamHo;

/**
 * Giấy tờ tuỳ thân bác sĩ phải ghi trước khi hoàn thành khám. Đặt lịch chỉ nhận SĐT, nên CCCD và số thẻ BHYT được ghi
 * lúc khám. 1 quy tắc duy nhất: medical-service chặn hoàn thành khám, booking-service trả danh sách cho màn hình bác sĩ.
 */
public final class DinhDanhKhiKham {

    /** Từ tuổi này (tính tới ngày khám) bệnh nhân phải có CCCD của chính mình. */
    public static final int TUOI_PHAI_CO_CCCD = 14;

    /** 1 giấy tờ còn thiếu; {@link #bienThe()} là đuôi khoá thông điệp {@code loi.THIEU_DINH_DANH_BENH_NHAN.*}. */
    public enum Thieu {
        /** Bệnh nhân từ 14 tuổi (hoặc chưa rõ tuổi, hoặc trẻ không có người giám hộ) chưa có CCCD. */
        CCCD("cccd"),
        /** Trẻ dưới 14 tuổi có người giám hộ: chưa có CCCD của trẻ, cũng chưa có CCCD của người giám hộ. */
        CCCD_GIAM_HO("cccdGiamHo"),
        /** Bệnh nhân khai có BHYT lúc đặt lịch mà hồ sơ chưa có số thẻ. */
        SO_BAO_HIEM_Y_TE("soBaoHiemYTe");

        private final String bienThe;

        Thieu(String bienThe) {
            this.bienThe = bienThe;
        }

        public String bienThe() {
            return bienThe;
        }
    }

    private DinhDanhKhiKham() {
    }

    /**
     * Các giấy tờ còn thiếu, theo thứ tự CCCD / CCCD người giám hộ rồi BHYT; rỗng = hoàn thành khám được.
     *
     * @param choGopHoSo hồ sơ có yêu cầu gộp đang chờ quản trị viên duyệt: số CCCD bác sĩ đã nhập nằm ở yêu cầu đó, coi
     *                   như hồ sơ đã có CCCD
     */
    public static List<Thieu> conThieu(LichHen lichHen, boolean choGopHoSo) {
        HoSoBenhNhan hoSo = lichHen.getHoSoBenhNhan();
        List<Thieu> thieu = new ArrayList<>();
        boolean coCccd = !rong(hoSo.getCccd()) || choGopHoSo;
        if (!coCccd) {
            LocalDate ngaySinh = hoSo.getNgaySinh();
            LocalDate ngayKham = lichHen.getKhungGio().getGioBatDau().toLocalDate();
            boolean duoiTuoi = ngaySinh != null && Period.between(ngaySinh, ngayKham).getYears() < TUOI_PHAI_CO_CCCD;
            NguoiGiamHo giamHo = lichHen.getNguoiGiamHo();
            boolean coGiamHo = giamHo != null && giamHo.getHoTen() != null;
            if (!duoiTuoi || !coGiamHo) {
                thieu.add(Thieu.CCCD);
            } else if (rong(giamHo.getCccd())) {
                thieu.add(Thieu.CCCD_GIAM_HO);
            }
        }
        if (lichHen.isCoBaoHiemYTe() && rong(hoSo.getSoBaoHiemYTe())) {
            thieu.add(Thieu.SO_BAO_HIEM_Y_TE);
        }
        return thieu;
    }

    private static boolean rong(String chuoi) {
        return chuoi == null || chuoi.isBlank();
    }

}
