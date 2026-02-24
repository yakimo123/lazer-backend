package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreatePrintPricingRequest;
import com.laserorder.backend.dto.response.PrintPricingResponse;

import java.util.List;

public interface PrintPricingService {
    PrintPricingResponse createPrintPricing(CreatePrintPricingRequest request);
    List<PrintPricingResponse> getAllPrintPricing();
}
