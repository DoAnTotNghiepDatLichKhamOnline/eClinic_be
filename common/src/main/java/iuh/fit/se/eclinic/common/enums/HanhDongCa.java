package iuh.fit.se.eclinic.common.enums;

/** Loại thay đổi của 1 dòng lịch sử ca làm việc (lich_su_thay_doi, loai = CA_LAM_VIEC). */
public enum HanhDongCa {
    TAO,
    SUA,
    HUY,
    /** Ca đã hủy khi bác sĩ ngừng công tác được khôi phục khi bác sĩ công tác lại. */
    KHOI_PHUC
}
