package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreatePaymentRequest;
import com.laserorder.backend.dto.response.PaymentResponse;
import com.laserorder.backend.service.VnPayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class VnPayServiceImpl implements VnPayService {

    @Value("${vnpay.url}")
    private String vnPayUrl;

    @Value("${vnpay.return-url}")
    private String returnUrl;

    @Value("${vnpay.tmn-code}")
    private String tmnCode;

    @Value("${vnpay.hash-secret}")
    private String hashSecret;

    @Override
    public String createPayment(HttpServletRequest request, CreatePaymentRequest createPaymentRequest) {
        Map<String, String> vnpParams = new HashMap<>();
        vnpParams.put("vnp_Version", "2.1.0");
        vnpParams.put("vnp_Command", "pay");
        vnpParams.put("vnp_TmnCode", tmnCode);
        vnpParams.put("vnp_Amount", String.valueOf(Integer.parseInt(createPaymentRequest.getAmount().toString()) * 100));
        vnpParams.put("vnp_CurrCode", "VND");

        String txnRef = String.valueOf(System.currentTimeMillis());

        vnpParams.put("vnp_TxnRef", txnRef);

        vnpParams.put("vnp_OrderInfo", "Thanh toan don hang");
        vnpParams.put("vnp_OrderType", "150001");
        vnpParams.put("vnp_Locale", "vn");

        vnpParams.put("vnp_ReturnUrl", returnUrl);

        String ipAddr = request.getRemoteAddr();
        vnpParams.put("vnp_IpAddr", ipAddr);

        vnpParams.put("vnp_CreateDate",
                new SimpleDateFormat("yyyyMMddHHmmss").format(new Date()));

        String query = buildQuery(vnpParams);

        String secureHash = hmacSHA512(hashSecret, query);

        System.out.println("VnPay URL: " + vnPayUrl + "?" + query + "&vnp_SecureHash=" + secureHash);
        System.out.println(returnUrl);

        return vnPayUrl + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    public static String hmacSHA512(String key, String data) {
        try {
            Mac hmac512 = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(), "HmacSHA512");
            hmac512.init(secretKey);

            byte[] bytes = hmac512.doFinal(data.getBytes());

            StringBuilder hash = new StringBuilder();
            for (byte b : bytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hash.append('0');
                hash.append(hex);
            }
            return hash.toString();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    public static String buildQuery(Map<String, String> params) {

        List<String> fieldNames = new ArrayList<>(params.keySet());
        Collections.sort(fieldNames);

        StringBuilder query = new StringBuilder();

        try {
            for (Iterator<String> itr = fieldNames.iterator(); itr.hasNext();) {

                String fieldName = itr.next();
                String fieldValue = params.get(fieldName);

                if (fieldValue != null && !fieldValue.isEmpty()) {

                    query.append(URLEncoder.encode(fieldName, "UTF-8"));
                    query.append("=");
                    query.append(URLEncoder.encode(fieldValue, "UTF-8"));

                    if (itr.hasNext()) {
                        query.append("&");
                    }
                }
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return query.toString();
    }
}
