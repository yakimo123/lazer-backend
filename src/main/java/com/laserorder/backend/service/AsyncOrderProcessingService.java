package com.laserorder.backend.service;

public interface AsyncOrderProcessingService {
    void processOrder(Long orderId);

    /**
     * Chuyển đổi file PNG sang SVG sử dụng vtracer.
     * 
     * @param pngPath Đường dẫn file PNG đầu vào
     * @param svgPath Đường dẫn file SVG đầu ra (tạm thời)
     * @return byte[] nội dung file SVG nếu thành công, null nếu thất bại
     */
    byte[] convertPngToSvg(java.nio.file.Path pngPath, java.nio.file.Path svgPath);

    /**
     * Tải dữ liệu từ URL.
     * 
     * @param url URL của file
     * @return byte[] nội dung file
     * @throws Exception nếu tải thất bại
     */
    byte[] downloadFromUrl(String url) throws Exception;
}
