package com.uet.auction.client.controller;

/**
 * Tiện ích danh mục sản phẩm — tránh switch/if-else lặp lại ở 5+ chỗ.
 */
public class CategoryUtils {

    /**
     * Tên hiển thị đầy đủ của danh mục.
     * Dùng thay cho switch trong SellerController.getCategoryDisplayName()
     * và các nơi tương tự.
     */
    public static String getDisplayName(String code) {
        if (code == null) return "Không rõ";
        switch (code.trim().toUpperCase()) {
            case "VEHICLE":     return "🚗 Xe cộ";
            case "ELECTRONICS": return "📱 Điện tử";
            case "ART":         return "🎨 Mỹ thuật";
            case "ANTIQUE":     return "🏺 Đồ cổ";
            case "GENERAL":     return "📦 Khác";
            default:            return code;
        }
    }

    /**
     * Nhãn 2 trường đặc thù của từng danh mục.
     * Dùng thay cho switch trong SellerController.getCategoryDetailLabels(),
     * AdminController.showPendingProductDetail(), showActiveProductDetail(),
     * ProfileController.buildPublicInfoPanel().
     * @return String[2] = {label trường 1, label trường 2}
     */
    public static String[] getDetailLabels(String code) {
        if (code == null) return new String[]{"THÔNG TIN 1", "THÔNG TIN 2"};
        switch (code.trim().toUpperCase()) {
            case "VEHICLE":     return new String[]{"Động cơ",         "Số km đã đi"};
            case "ELECTRONICS": return new String[]{"Hãng sản xuất",    "Bảo hành (tháng)"};
            case "ART":         return new String[]{"Tác giả / Họa sĩ", "Năm sáng tác"};
            case "ANTIQUE":     return new String[]{"Thời kỳ / Triều đại","Chất liệu"};
            default:            return new String[]{"Mô tả ngắn",       "Tình trạng"};
        }
    }

    /**
     * Mô tả chi tiết để hiển thị trên card sản phẩm (có ký hiệu •).
     * Dùng thay cho if-else trong HomeController.createAuctionCard()
     * và SellerController.
     */
    public static String buildDetailText(String category, String d1, String d2) {
        String[] labels = getDetailLabels(category);
        return "• " + labels[0] + ": " + d1 + "\n• " + labels[1] + ": " + d2;
    }
}
