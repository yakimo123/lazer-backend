package com.laserorder.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.laserorder.backend.config.GeminiProperties;
import com.laserorder.backend.dto.request.GeminiRequest;
import com.laserorder.backend.dto.request.SvgAnalysisGeminiRequest.CustomSizePolicy;
import com.laserorder.backend.dto.request.SvgAnalysisGeminiRequest.PrintPricingDto;
import com.laserorder.backend.dto.response.GeminiResponse;
import com.laserorder.backend.dto.response.SvgAnalysisGeminiResponse;
import com.laserorder.backend.dto.response.SvgAnalysisResponse;
import com.laserorder.backend.entity.PrintPricing;
import com.laserorder.backend.service.GeminiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of GeminiService using WebClient to call Gemini REST API.
 */
@Service
@RequiredArgsConstructor
@Slf4j
class GeminiServiceImpl implements GeminiService {

    private final WebClient geminiWebClient;
    private final GeminiProperties geminiProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ── Phase 2: clean ảnh ────────────────────────────────────────
    @Override
    public Mono<GeminiResponse> processImage(byte[] imageData, String mimeType, String prompt) {
        log.info("Processing image with Gemini AI. MimeType: {}", mimeType);

        String base64Image = Base64.getEncoder().encodeToString(imageData);

        // FIX: chỉ append basePrompt ở Phase 2
        String fullPrompt = prompt + ". " + geminiProperties.getBasePrompt();

        GeminiRequest request = GeminiRequest.forImageGeneration(base64Image, mimeType, fullPrompt);

        return callGeminiApi(request, true); // true = expect image
    }

    @Override
    public Mono<GeminiResponse> generateImage(String prompt) {
        log.info("Generating image from text prompt");

        String fullPrompt = prompt + ". " + geminiProperties.getBasePrompt();
        GeminiRequest request = GeminiRequest.forTextToImage(fullPrompt);

        return callGeminiApi(request, true); // true = expect image
    }

    // ── Phase 4: phân tích size ───────────────────────────────────
    @Override
    public Mono<SvgAnalysisGeminiResponse> recommend(
            byte[] cleanedPngBytes,
            SvgAnalysisResponse metrics,
            List<PrintPricing> availableSizes,
            CustomSizePolicy policy) {

        log.info("Requesting SVG size recommendation from Gemini AI");

        try {
            List<PrintPricingDto> dtos = availableSizes.stream()
                    .map(p -> {
                        SizeDimension dim = SizeDimension.parse(p.getSize());
                        return PrintPricingDto.builder()
                                .id(p.getId())
                                .size(p.getSize())
                                .widthMm(dim.widthMm())
                                .heightMm(dim.heightMm())
                                .ratio(dim.ratio())
                                .basePrice(p.getBasePrice())
                                .build();
                    })
                    .toList();

            String pngBase64   = Base64.getEncoder().encodeToString(cleanedPngBytes);

            // FIX: KHÔNG append basePrompt — dùng promptText thuần
            String promptText  = buildPromptText(metrics, dtos, policy);

            GeminiRequest request = GeminiRequest.forImageGeneration(pngBase64, "image/png", promptText);
            request.getGenerationConfig().setResponseModalities(List.of("TEXT"));

            return callGeminiApi(request, false) // false = expect text only
                    .flatMap(response -> {
                        Optional<String> jsonText = response.extractText();
                        if (jsonText.isEmpty()) {
                            return Mono.error(new RuntimeException("Gemini returned empty text"));
                        }
                        try {
                            String clean = cleanJsonResponse(jsonText.get());
                            log.info("Gemini raw JSON: {}", clean);

                            return Mono.just(objectMapper.readValue(clean, SvgAnalysisGeminiResponse.class));
                        } catch (Exception e) {
                            log.error("Failed to parse Gemini JSON: {}", e.getMessage());
                            return Mono.error(e);
                        }
                    });

        } catch (Exception e) {
            log.error("Error preparing recommendation request: {}", e.getMessage());
            return Mono.error(e);
        }
    }

    // ── callGeminiApi: nhận thêm flag expectImage ─────────────────
    private Mono<GeminiResponse> callGeminiApi(GeminiRequest request, boolean expectImage) {
        String endpoint = String.format("/models/%s:generateContent?key=%s",
                geminiProperties.getModel(),
                geminiProperties.getKey());

        return geminiWebClient
                .post()
                .uri(endpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(GeminiResponse.class)
                .doOnSuccess(response -> {
                    // FIX: log đúng theo từng phase
                    if (expectImage) {
                        if (response.extractImage().isPresent()) {
                            log.info("Gemini trả về IMAGE thành công");
                        } else {
                            log.warn("Gemini KHÔNG trả về image như mong đợi");
                        }
                    } else {
                        if (response.extractText().isPresent()) {
                            log.info("Gemini trả về TEXT thành công");
                        } else {
                            log.warn("Gemini KHÔNG trả về text như mong đợi");
                        }
                    }
                })
                .doOnError(error -> {
                    if (error instanceof WebClientResponseException wcre) {
                        log.error("Gemini API error: {} - {}", wcre.getStatusCode(), wcre.getResponseBodyAsString());
                    } else {
                        log.error("Error calling Gemini API: {}", error.getMessage());
                    }
                });
    }

    // ── buildPromptText: KHÔNG có basePrompt ─────────────────────
    private String buildPromptText(
            SvgAnalysisResponse metrics,
            List<PrintPricingDto> dtos,
            CustomSizePolicy policy) throws Exception {

        String analysisJson = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(metrics);
        String pricingJson  = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(dtos);
        String policyJson   = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(policy);

        return String.format("""
            Đây là ảnh B&W đã được xử lý để khắc laser.
            Hãy nhìn vào ảnh và phân tích để gợi ý kích thước khắc phù hợp nhất.

            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            THÔNG SỐ KỸ THUẬT ĐẠ ĐO TỪ FILE VECTOR (không tính lại):
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            %s

            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            CÁC GÓI KÍCH THƯỚC CÓ SẴN:
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            %s

            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            CHÍNH SÁCH CUSTOM SIZE:
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            %s

            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            QUY TẮC ĐÁNH GIÁ GÓI CÓ SẴN (PRESET):
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            Hệ thống backend ĐÃ CÓ TÍNH NĂNG AUTO-SCALE: mọi ảnh gửi vào sẽ được tự động thu phóng (giữ nguyên aspect ratio gốc) sao cho lọt lòng vừa khít bên trong kích thước của gói PrintPricing. Do đó kích thước khắc thực tế có thể sẽ nhỏ hơn kích thước gói.
            
            Cách tính kích thước khắc hiệu dụng (effective size):
              scale = min(presetWidth / imageWidth, presetHeight / imageHeight)
              effectiveWidth  = imageWidth  * scale
              effectiveHeight = imageHeight * scale

            Một gói là ELIGIBLE khi thỏa CẢ 3 điều kiện:
              1. SAFETY (An toàn khắc): Kích thước khắc HIỆU DỤNG (effectiveWidth, effectiveHeight) PHẢI lớn hơn kích thước tối thiểu đảm bảo an toàn (recommendedMinWidthMm, recommendedMinHeightMm).
              2. ECONOMY (Tiết kiệm phôi): Hình không bị lọt thỏm quá mức trong gói. Phần diện tích dư thừa của phôi sau khi auto-scale không được quá 40%% (fillRatioPercent >= 60%%).
              3. VISUAL: nhìn ảnh, chi tiết quan trọng vẫn đọc được ở phần kích thước hiệu dụng đó.

            Nếu KHÔNG có gói nào ELIGIBLE → strategy = USE_CUSTOM
            Nếu CÓ ít nhất 1 gói ELIGIBLE:
              - Gói lấp đầy tốt và kích thước an toàn ráp vô khớp       → strategy = USE_PRESET
              - Preset xài tạm được nhưng nếu theo Custom Size sẽ đẹp hơn, tối ưu phôi hơn nhiều → strategy = PRESET_WITH_CUSTOM_OPTION

            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            QUY TẮC ĐỀ XUẤT KÍCH THƯỚC TÙY CHỈNH (CUSTOM SIZE):
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            Khi chọn `strategy` là USE_CUSTOM hoặc PRESET_WITH_CUSTOM_OPTION, bạn PHẢI tự tính toán một Custom Size tuyệt vời nhất để đề xuất trong object `primary` hoặc `alternatives` (với "type": "CUSTOM").
            Yêu cầu bắt buộc khi tạo Custom Size:
              1. BẮT BUỘC tôn trọng tỷ lệ khung hình (aspect ratio) của ảnh gốc.
              2. Kích thước đề xuất PHẢI lớn hơn hoặc bằng kích thước an toàn tối thiểu.
              3. PHẢI nằm trong vùng cho phép của CHÍNH SÁCH CUSTOM SIZE (không vượt quá min/max width/height).
              4. PHẢI làm tròn kích thước theo `stepMm` trong chính sách (ví dụ step 5mm thì số đo phải là 50, 55, 60...).

            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            CẤU TRÚC JSON TRẢ VỀ (BẮT BUỘC):
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            {
              "overallComplexity": "SIMPLE|MEDIUM|COMPLEX",
              "riskAreas": [
                {
                  "zone": "vị trí trên ảnh",
                  "risk": "BURN|OVERLAP|DETAIL_LOSS",
                  "severity": "LOW|MEDIUM|HIGH",
                  "description": "mô tả chi tiết"
                }
              ],
              "presetEvaluations": [
                {
                  "presetId": 123,
                  "size": "100x60",
                  "widthMm": 100.0,
                  "heightMm": 60.0,
                  "eligible": true,
                  "safetyPass": true,
                  "ratioPass": true,
                  "visualPass": true,
                  "verdict": "ACCEPTED|REJECTED",
                  "rejectedReasons": [],
                  "fillRatioPercent": 85.5,
                  "effectiveSize": "80x60",
                  "issues": []
                }
              ],
              "recommendation": {
                "strategy": "USE_PRESET|USE_CUSTOM|PRESET_WITH_CUSTOM_OPTION",
                "primary": {
                  "type": "PRESET|CUSTOM",
                  "presetId": 123,
                  "size": "100x60",
                  "widthMm": 100.0,
                  "heightMm": 60.0,
                  "confidence": 0.95,
                  "reason": "lý do chọn",
                  "estimatedPrice": 15000,
                  "tradeoff": "mô tả sự đánh đổi"
                },
                "alternatives": [],
                "customSizeNote": "ghi chú",
                "whyNotPreset": "lý do nếu không chọn"
              }
            }

            Chỉ được dùng đúng các field trong schema trên. KHÔNG thêm field mới. 
            Trả về JSON duy nhất, KHÔNG thêm text giải thích ngoài JSON.
            """,
                analysisJson, pricingJson, policyJson);
    }

    private String cleanJsonResponse(String response) {
        if (response.startsWith("```json")) response = response.substring(7);
        else if (response.startsWith("```")) response = response.substring(3);
        if (response.endsWith("```")) response = response.substring(0, response.length() - 3);
        return response.trim();
    }
}