package com.laserorder.backend.dto.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter @Builder
public class SvgAnalysisResponse {
    private Integer totalPaths;
    private Integer totalNodes;
    private Double minStrokeWidthPx;
    private Double aspectRatio;
    private Double density;
    private String complexity; // SIMPLE, MEDIUM, COMPLEX
    private Double recommendedMinWidthMm;
    private Double recommendedMinHeightMm;
}
