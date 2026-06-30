package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.request.SePayWebhookRequest;
import hunglcb.example.module5.entity.*;
import hunglcb.example.module5.enums.BookingStatus;
import hunglcb.example.module5.enums.PaymentMethod;
import hunglcb.example.module5.enums.PaymentStatus;
import hunglcb.example.module5.repository.*;
import hunglcb.example.module5.service.UserService;
import hunglcb.example.module5.service.impl.BookingCheckoutService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
@Slf4j
public class SePayWebhookController {

    private final PendingPaymentRepository pendingPaymentRepository;
    private final SeatRepository seatRepository;
    private final TicketRepository ticketRepository;
    private final ShowtimeRepository showtimeRepository;
    private final BookingCheckoutService bookingCheckoutService;
    private final UserService userService;

    @PostMapping("/sepay")
    public ResponseEntity<Map<String, Object>> handleSePayWebhook(
            @RequestBody SePayWebhookRequest webhook,
            @RequestHeader(value = "X-Forwarded-For", required = false) String forwardedFor,
            HttpServletRequest request) {

        // Lấy IP của client
        String clientIP = getClientIP(request, forwardedFor);
        log.info("Received SePay webhook from IP: {} - Data: {}", clientIP, webhook);

        Map<String, Object> response = new HashMap<>();

        try {
            // Kiểm tra nội dung giao dịch
            String content = webhook.getTransactionContent();
            if (content == null || content.isEmpty()) {
                log.warn("Empty transaction content");
                response.put("success", false);
                response.put("message", "Empty transaction content");
                return ResponseEntity.badRequest().body(response);
            }

            // Tìm mã đơn hàng từ nội dung (format: "ORDER123456789 Thanh toan ve xem phim")
            String orderId = extractOrderId(content);
            if (orderId == null) {
                log.warn("Order ID not found in content: {}", content);
                response.put("success", false);
                response.put("message", "Order ID not found");
                return ResponseEntity.badRequest().body(response);
            }

            log.info("Extracted order ID: {}", orderId);

            // Tìm pending payment
            PendingPayment pendingPayment = pendingPaymentRepository
                    .findByOrderIdAndStatus(orderId, "PENDING")
                    .orElse(null);

            if (pendingPayment == null) {
                log.warn("Pending payment not found or already processed for order: {}", orderId);
                response.put("success", false);
                response.put("message", "Payment not found or already processed");
                return ResponseEntity.badRequest().body(response);
            }

            // Kiểm tra đã hết hạn chưa
            if (LocalDateTime.now().isAfter(pendingPayment.getExpiresAt())) {
                log.warn("Payment expired for order: {}", orderId);
                pendingPayment.setStatus("EXPIRED");
                pendingPaymentRepository.save(pendingPayment);
                response.put("success", false);
                response.put("message", "Payment expired");
                return ResponseEntity.badRequest().body(response);
            }

            // Kiểm tra số tiền
            Integer amountReceived = webhook.getTransferAmount() != null
                    ? webhook.getTransferAmount()
                    : webhook.getAmountIn();

            if (amountReceived == null || amountReceived < pendingPayment.getTotalPrice().intValue()) {
                log.warn("Amount mismatch. Expected: {}, Received: {}",
                        pendingPayment.getTotalPrice(), amountReceived);
                response.put("success", false);
                response.put("message", "Amount mismatch");
                return ResponseEntity.badRequest().body(response);
            }

            // Kiểm tra ghế còn trống trước khi tạo booking
            List<String> seatCodes = Arrays.stream(pendingPayment.getSeats().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();

            String seatError = validateSeatsAvailability(pendingPayment.getShowtimeId(), seatCodes);
            if (seatError != null) {
                log.warn("Seat validation failed: {}", seatError);
                pendingPayment.setStatus("FAILED");
                pendingPaymentRepository.save(pendingPayment);
                response.put("success", false);
                response.put("message", seatError);
                return ResponseEntity.badRequest().body(response);
            }

            // Xử lý thanh toán thành công
            User user = pendingPayment.getUser();

            // Tạo booking
            bookingCheckoutService.checkoutAndSendEmail(
                    pendingPayment.getShowtimeId(),
                    seatCodes,
                    pendingPayment.getTotalPrice(),
                    PaymentMethod.SEPAY,
                    user,
                    null
            );
            

            // Cập nhật trạng thái
            pendingPayment.setStatus("COMPLETED");
            pendingPayment.setCompletedAt(LocalDateTime.now());
            pendingPaymentRepository.save(pendingPayment);

            log.info("Payment completed successfully for order: {}", orderId);

            response.put("success", true);
            response.put("message", "Payment processed successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Error processing webhook", e);
            response.put("success", false);
            response.put("message", "Internal error: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    private String extractOrderId(String content) {
        // Tìm mã đơn hàng theo pattern "ORDER + số"
        String[] parts = content.split("\\s+");
        for (String part : parts) {
            if (part.startsWith("ORDER")) {
                return part;
            }
        }
        return null;
    }

    /**
     * Kiểm tra ghế đã bán hay chưa (booking CONFIRMED/PENDING).
     * Trả về message lỗi nếu có ghế đã bán hoặc không tồn tại, null nếu hợp lệ.
     */
    private String validateSeatsAvailability(Integer showtimeId, List<String> seatCodes) {
        Showtime showtime = showtimeRepository.findById(showtimeId).orElse(null);
        if (showtime == null || showtime.getRoom() == null) {
            return "Showtime not found";
        }

        Map<String, Seat> seatMap = seatRepository.findActiveSeatsOrderedByRoomId(showtime.getRoom().getId())
                .stream()
                .collect(Collectors.toMap(
                        s -> (s.getRowName() + s.getSeatNumber()).toUpperCase(Locale.ROOT),
                        s -> s
                ));

        for (String code : seatCodes) {
            Seat seat = seatMap.get(code.toUpperCase(Locale.ROOT));
            if (seat == null) {
                return "Seat not found: " + code;
            }
            boolean booked = ticketRepository.isSeatBooked(showtimeId, seat.getId());
            if (booked) {
                return "Seat already sold: " + code;
            }
        }
        return null;
    }

    private String getClientIP(HttpServletRequest request, String forwardedFor) {
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

}