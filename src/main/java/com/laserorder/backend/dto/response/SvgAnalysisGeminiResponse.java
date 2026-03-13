package com.laserorder.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SvgAnalysisGeminiResponse {
    private String overallComplexity;
    private List<RiskArea> riskAreas;
    private List<PresetEvaluation> presetEvaluations;
    private Recommendation recommendation;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiskArea {
        private String zone;
        private String risk; // BURN, OVERLAP, DETAIL_LOSS
        private String severity; // LOW, MEDIUM, HIGH
        private String description;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PresetEvaluation {
        private Long presetId;
        private String size;
        private Double widthMm;
        private Double heightMm;
        private boolean eligible;
        private boolean safetyPass;
        private boolean ratioPass;
        private boolean visualPass;
        private String verdict; // REJECTED, ACCEPTED
        private List<String> rejectedReasons;
        private Double fillRatioPercent;
        private String effectiveSize;
        private List<String> issues;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Recommendation {
        private String strategy; // USE_PRESET, USE_CUSTOM, PRESET_WITH_CUSTOM_OPTION
        private RecommendedItem primary;
        private List<RecommendedItem> alternatives;
        private String customSizeNote;
        private String whyNotPreset;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecommendedItem {
        private String type; // PRESET, CUSTOM
        private Long presetId;
        private String size;
        private Double widthMm;
        private Double heightMm;
        private Double confidence;
        private String reason;
        private Double estimatedPrice;
        private String tradeoff;
    }
}
