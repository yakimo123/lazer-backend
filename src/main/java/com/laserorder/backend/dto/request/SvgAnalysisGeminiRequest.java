package com.laserorder.backend.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SvgAnalysisGeminiRequest {
    private String svgContent;
    private SvgAnalysisData analysis;
    private List<PrintPricingDto> availableSizes;
    private CustomSizePolicy customSizePolicy;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SvgAnalysisData {
        private Integer totalPaths;
        private Integer totalNodes;
        private Double minStrokeWidthPx;
        private Double aspectRatio;
        private Double density;
        private String complexity;
        private Double recommendedMinWidthMm;
        private Double recommendedMinHeightMm;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PrintPricingDto {
        private Long id;
        private String size;
        private Double widthMm;
        private Double heightMm;
        private Double ratio;
        private BigDecimal basePrice;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomSizePolicy {
        private boolean allowed;
        private Double minWidthMm;
        private Double maxWidthMm;
        private Double minHeightMm;
        private Double maxHeightMm;
        private Double stepMm;
        private BigDecimal pricePerCm2;
        private String note;
    }
}
