package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * Request DTO để admin override thông số khắc laser của một Order cụ thể.
 * Dùng cho PATCH /api/v1/orders/{id}/engraving-parameters
 */
@Getter @Setter
public class UpdateEngravingParameterRequest {

    @NotNull
    @Min(1) @Max(100)
    private Integer power;   // Công suất laser (%)

    @NotNull
    @Min(1)
    private Integer speed;   // Tốc độ (mm/min)

    @NotNull
    @Min(1)
    private Integer dpi;     // Độ phân giải

    @NotNull
    @Min(1)
    private Integer passes;  // Số lần chạy lại

    @NotBlank
    private String mode;     // RASTER hoặc VECTOR
}
