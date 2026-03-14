package com.laserorder.backend.service;

import com.laserorder.backend.dto.response.SvgAnalysisResponse;

public interface SvgAnalysisService {
    /**
     * Phân tích file SVG để tính toán các chỉ số kỹ thuật phục vụ khắc laser.
     * @param svgContent Nội dung file SVG dạng byte array
     * @return SvgAnalysisResponse Chứa các thông số phân tích
     */
    SvgAnalysisResponse analyzeSvg(byte[] svgContent);
}
