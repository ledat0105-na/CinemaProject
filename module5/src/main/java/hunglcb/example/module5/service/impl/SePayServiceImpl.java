package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.dto.response.SePayResponse;
import hunglcb.example.module5.service.SePayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
@Slf4j
public class SePayServiceImpl implements SePayService {

    @Value("${sepay.account.number}")
    private String accountNumber;

    @Value("${sepay.bank.code}")
    private String bankCode;

    private static final String SEPAY_QR_URL = "https://qr.sepay.vn/img";

    @Override
    public SePayResponse createPaymentQR(String orderId, Integer amount, String description) {
        try {
            // Tạo nội dung chuyển khoản
            String content = String.format("%s %s", orderId, description);

            // Tạo URL QR code chuẩn VietQR từ SePay
            String qrUrl = String.format("%s?acc=%s&bank=%s&amount=%d&des=%s",
                    SEPAY_QR_URL,
                    accountNumber,
                    bankCode,
                    amount,
                    URLEncoder.encode(content, StandardCharsets.UTF_8));

            log.info("Generated SePay QR URL: {}", qrUrl);

            // Trả về response
            SePayResponse.Data data = SePayResponse.Data.builder()
                    .qr(qrUrl)
                    .content(content)
                    .build();

            return SePayResponse.builder()
                    .status(200)
                    .message("Success")
                    .data(data)
                    .build();

        } catch (Exception e) {
            log.error("Error creating SePay QR: ", e);
            return SePayResponse.builder()
                    .status(500)
                    .message("Error: " + e.getMessage())
                    .build();
        }
    }
}

