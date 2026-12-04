package iuh.fit.se.eclinic.common.enums;

/** Trạng thái của 1 lịch hẹn trong hàng đợi khám trong ngày của bác sĩ. */
public enum TrangThaiHangDoi {
    /** Chưa được gọi (mặc định khi đặt lịch), hoặc được đưa lại hàng đợi sau khi vắng mặt (xếp sau cùng). */
    CHO_KHAM,
    /**
     * Bác sĩ đã gọi vào khám, chưa ghi nhận kết quả; 1 bác sĩ có thể có nhiều lượt như vậy cùng lúc (vd chờ kết quả cận
     * lâm sàng).
     */
    DANG_KHAM,
    /** Đã gọi mà bệnh nhân không có mặt; bác sĩ gọi lại hoặc đưa lại hàng đợi được trong ngày. */
    VANG_MAT,
    /** Đã ghi nhận kết quả khám: chỉ để hiển thị, không bao giờ lưu vào cột. */
    DA_KHAM
}
