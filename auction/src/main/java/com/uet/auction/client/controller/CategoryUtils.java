package com.uet.auction.client.controller;

public class CategoryUtils {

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

    public static String buildDetailText(String category, String d1, String d2) {
        String[] labels = getDetailLabels(category);
        return "• " + labels[0] + ": " + d1 + "\n• " + labels[1] + ": " + d2;
    }
}
