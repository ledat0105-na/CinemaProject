package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.request.CreateBookingRequest;
import hunglcb.example.module5.entity.Booking;
import hunglcb.example.module5.entity.PendingPayment;
import hunglcb.example.module5.entity.PromotionCode;
import hunglcb.example.module5.entity.Staff;
import hunglcb.example.module5.enums.PromotionCodeStatus;
import hunglcb.example.module5.repository.PendingPaymentRepository;
import hunglcb.example.module5.repository.PromotionCodeRepository;
import hunglcb.example.module5.service.PromotionCodeService;
import hunglcb.example.module5.service.impl.StaffBookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payment")
public class StaffCheckoutController {

    @Autowired
    private PendingPaymentRepository pendingPaymentRepository;

    @Autowired
    private PromotionCodeRepository promotionCodeRepository;

    @Autowired
    private PromotionCodeService promotionCodeService;

    @GetMapping("/status/{orderId}")
    public ResponseEntity<Map<String, Object>> getPaymentStatus(@PathVariable String orderId) {
        Map<String, Object> response = new HashMap<>();

        PendingPayment payment = pendingPaymentRepository
                .findByOrderId(orderId)
                .orElse(null);

        if (payment == null) {
            response.put("status", "NOT_FOUND");
            return ResponseEntity.ok(response);
        }

        response.put("status", payment.getStatus());
        response.put("orderId", payment.getOrderId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{orderId}/finalize-promo")
    @Transactional
    public ResponseEntity<?> finalizePromo(@PathVariable String orderId) {

        PendingPayment payment = pendingPaymentRepository
                .findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Pending payment not found"));

        // 1. Chưa thanh toán → không làm gì
        if (!"COMPLETED".equals(payment.getStatus())) {
            return ResponseEntity.badRequest().body("Payment not completed");
        }

        // 2. Không có promo → kết thúc
        if (payment.getPromoCode() == null || payment.getPromoCode().isBlank()) {
            return ResponseEntity.ok("No promo used");
        }

        // 3. Tìm promotion_code bằng code_value
        PromotionCode promo = promotionCodeRepository
                .findByCodeValue(payment.getPromoCode())
                .orElseThrow(() -> new RuntimeException("Promo code not found"));

        // 4. Đã USED rồi → idempotent
        if (promo.getStatus() == PromotionCodeStatus.USED) {
            return ResponseEntity.ok("Promo already used");
        }

        // 5. Update promo
        promo.setStatus(PromotionCodeStatus.USED);
        promo.setUsedAt(LocalDateTime.now());
        promotionCodeRepository.save(promo);

        return ResponseEntity.ok("Promo updated successfully");
    }


}

