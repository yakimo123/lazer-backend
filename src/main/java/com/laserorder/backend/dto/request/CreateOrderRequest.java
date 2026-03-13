package com.laserorder.backend.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CreateOrderRequest {

    private Long userId; // Nullable for guest

    private String customerName;

    private String customerPhone;

    private String shippingAddress;

    /**
     * ID of the selected PrintPricing configuration.
     * This determines the material, laser machine, size, and price of the order.
     * Call GET /api/v1/print-pricing to get the available options.
     */
    @NotNull
    private Long printPricingId;

    /**
     * ID of the single image to be engraved.
     * Only one image is allowed per order.
     */
    @NotNull
    private Long imageId;

    /**
     * Optional custom size (e.g., recommended by AI).
     * If provided, this size will be used instead of auto-calculating 
     * a proportional size from the print pricing configuration.
     */
    private String size;
}
