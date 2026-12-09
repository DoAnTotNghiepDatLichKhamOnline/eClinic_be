package iuh.fit.se.eclinic.chatbot.service;

/**
 * Người đang gửi tin nhắn, nhìn từ các hàm tra cứu dữ liệu CÁ NHÂN ({@link TraCuuPhongKham}).
 *
 * @param diaChiIp IP của người chat (gateway ghi vào X-Forwarded-For), gửi kèm khi đặt lịch hộ để giới hạn đặt lịch theo
 *                 IP đếm đúng người đó chứ không phải chatbot-service
 */
public record NguoiHoi(String token, boolean duocTraCuuCaNhan, boolean daDongY, String diaChiIp) {

    public static final NguoiHoi KHONG_CO_DU_LIEU_CA_NHAN = new NguoiHoi(null, false, false, null);

    /** Được đọc dữ liệu cá nhân ngay bây giờ. */
    public boolean duocDoc() {
        return duocTraCuuCaNhan && daDongY;
    }

    /** Không in token, IP ra log dù vô tình. */
    @Override
    public String toString() {
        return "NguoiHoi[duocTraCuuCaNhan=" + duocTraCuuCaNhan + ", daDongY=" + daDongY + "]";
    }

}
