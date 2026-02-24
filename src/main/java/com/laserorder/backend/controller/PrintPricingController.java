package com.laserorder.backend.controller;

import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.request.CreatePrintPricingRequest;
import com.laserorder.backend.dto.response.PrintPricingResponse;
import com.laserorder.backend.service.PrintPricingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/print-pricing")
@RequiredArgsConstructor
@Slf4j
public class PrintPricingController {
    private final PrintPricingService printPricingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PrintPricingResponse> create(@Valid @RequestBody CreatePrintPricingRequest request) {
        return ApiResponse.success(printPricingService.createPrintPricing(request));
    }

    @GetMapping
    public ApiResponse<List<PrintPricingResponse>> getAll() {
        return ApiResponse.success(printPricingService.getAllPrintPricing());
    }
}
