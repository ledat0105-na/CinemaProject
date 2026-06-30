package hunglcb.example.module5.service.impl;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import hunglcb.example.module5.dto.response.ShowtimeDetailDTO;
import hunglcb.example.module5.entity.*;
import hunglcb.example.module5.enums.BookingStatus;
import hunglcb.example.module5.enums.PaymentMethod;
import hunglcb.example.module5.enums.PointTransactionType;
import hunglcb.example.module5.repository.*;
import hunglcb.example.module5.security.CustomUserDetails;
import hunglcb.example.module5.service.EmailService;
import hunglcb.example.module5.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BookingCheckoutService {

    private final ShowtimeRepository showtimeRepository;
    private final SeatRepository seatRepository;
    private final TicketRepository ticketRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final PointHistoryRepository pointHistoryRepository;
    private final EmailService emailService;
    private final IUserService userService;

    @Transactional
    public Booking checkoutAndSendEmail(Integer showtimeId,
                                        List<String> seatCodes,
                                        BigDecimal totalPrice,
                                        PaymentMethod paymentMethod,
                                        User user,
                                        BigDecimal pointsToRedeem) {
        if (showtimeId == null || seatCodes == null || seatCodes.isEmpty()) {
            throw new IllegalArgumentException("Thiếu thông tin suất chiếu hoặc ghế");
        }
        Showtime showtime = showtimeRepository.findByIdWithDetails(showtimeId)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy suất chiếu"));

        // Map seat code -> Seat
        Map<String, Seat> seatMap = seatRepository.findActiveSeatsOrderedByRoomId(showtime.getRoom().getId())
                .stream()
                .collect(HashMap::new,
                        (m, s) -> m.put((s.getRowName() + s.getSeatNumber()).toUpperCase(Locale.ROOT), s),
                        HashMap::putAll);

        List<Seat> seats = new ArrayList<>();
        for (String code : seatCodes) {
            if (code == null || code.isBlank()) continue;
            Seat seat = seatMap.get(code.trim().toUpperCase(Locale.ROOT));
            if (seat == null) {
                throw new IllegalArgumentException("Ghế không hợp lệ: " + code);
            }
            if (ticketRepository.isSeatBooked(showtimeId, seat.getId())) {
                throw new IllegalStateException("Ghế đã bán: " + code);
            }
            seats.add(seat);
        }
        if (seats.isEmpty()) {
            throw new IllegalArgumentException("Không có ghế hợp lệ");
        }

        BigDecimal finalTotal = totalPrice != null ? totalPrice : BigDecimal.ZERO;
        Booking booking = Booking.builder()
                .user(user)
                .customerName(user != null ? user.getFullName() : null)
                .customerEmail(user != null ? user.getEmail() : null)
                .customerPhone(user != null ? user.getPhone() : null)
                .bookingDate(LocalDateTime.now())
                .totalPrice(finalTotal)
                .status(BookingStatus.CONFIRMED)
                .paymentMethod(paymentMethod != null ? paymentMethod : PaymentMethod.SEPAY)
                .build();
        booking = bookingRepository.save(booking);

        List<Ticket> tickets = new ArrayList<>();
        for (Seat seat : seats) {
            BigDecimal price = calculateSeatPrice(showtime, seat);
            tickets.add(Ticket.builder()
                    .booking(booking)
                    .showtime(showtime)
                    .seat(seat)
                    .price(price)
                    .scanned(false)
                    .build());
        }
        ticketRepository.saveAll(tickets);

        // Track if user points were updated to refresh authentication once at the end
        boolean pointsUpdated = false;

        // Redeem points if needed
        if (user != null && paymentMethod == PaymentMethod.POINT) {
            BigDecimal redeem = Optional.ofNullable(pointsToRedeem).orElse(finalTotal);
            if (redeem.compareTo(BigDecimal.ZERO) < 0) {
                redeem = BigDecimal.ZERO;
            }
            int currentPoints = Optional.ofNullable(user.getLoyaltyPoints()).orElse(0);
            int redeemAmount = redeem.intValue();
            if (redeemAmount > currentPoints) {
                throw new IllegalStateException("Điểm không đủ để đổi vé");
            }
            int remaining = currentPoints - redeemAmount;
            user.setLoyaltyPoints(Math.max(remaining, 0));
            userRepository.save(user);
            
            // Tạo record trong point_history khi đổi điểm
            if (redeemAmount > 0) {
                pointHistoryRepository.save(
                    PointHistory.builder()
                        .user(user)
                        .booking(booking)
                        .pointsAmount(-redeemAmount) // Số âm cho REDEEM
                        .type(PointTransactionType.REDEEM)
                        .description("Đổi điểm mua vé - Booking #" + booking.getId())
                        .createdAt(LocalDateTime.now())
                        .build()
                );
            }
            pointsUpdated = true;
        }

        // Award points: 5% of total payment amount
        if (user != null && finalTotal.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal pointsToAward = finalTotal.multiply(new BigDecimal("0.05"));
            int pointsToAdd = pointsToAward.intValue();
            if (pointsToAdd > 0) {
                int currentPoints = Optional.ofNullable(user.getLoyaltyPoints()).orElse(0);
                user.setLoyaltyPoints(currentPoints + pointsToAdd);
                userRepository.save(user);
                
                // Tạo record trong point_history khi cộng điểm
                pointHistoryRepository.save(
                    PointHistory.builder()
                        .user(user)
                        .booking(booking)
                        .pointsAmount(pointsToAdd) // Số dương cho EARN
                        .type(PointTransactionType.EARN)
                        .description("Tích điểm đơn hàng #" + booking.getId() )
                        .createdAt(LocalDateTime.now())
                        .build()
                );
                pointsUpdated = true;
            }
        }

        // Refresh authentication once after all point updates to update points in session
        // Use TransactionSynchronization to refresh after transaction commits
        if (user != null && pointsUpdated) {
            final String username = user.getUsername();
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        refreshUserAuthentication(username);
                    }
                });
            } else {
                // If no transaction, refresh immediately
                refreshUserAuthentication(username);
            }
        }

        sendBookingEmail(booking, showtime, seatCodes, finalTotal);
        return booking;
    }

    private BigDecimal calculateSeatPrice(Showtime showtime, Seat seat) {
        BigDecimal base = Optional.ofNullable(showtime.getBasePrice()).orElse(BigDecimal.ZERO);
        BigDecimal day = Optional.ofNullable(showtime.getCopiedDaySurcharge()).orElse(BigDecimal.ZERO);
        BigDecimal format = Optional.ofNullable(showtime.getCopiedFormatSurcharge()).orElse(BigDecimal.ZERO);
        BigDecimal seatSurcharge = Optional.ofNullable(seat.getSeatType())
                .map(SeatType::getSurchargePrice)
                .orElse(BigDecimal.ZERO);
        return base.add(day).add(format).add(seatSurcharge);
    }

    private void sendBookingEmail(Booking booking,
                                  Showtime showtime,
                                  List<String> seatCodes,
                                  BigDecimal totalPrice) {
        if (booking.getCustomerEmail() == null || booking.getCustomerEmail().isBlank()) {
            return;
        }
        String qrContent = "BOOKING:" + booking.getId() +
                ";SHOWTIME:" + showtime.getId() +
                ";SEATS:" + String.join(",", seatCodes) +
                ";TOTAL:" + totalPrice;

        byte[] qrBytes = generateQrBytes(qrContent);

        String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <style>
                        body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 20px; }
                        .container { max-width: 600px; margin: 0 auto; background: white; border-radius: 10px; overflow: hidden; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
                        .header { background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); padding: 30px; text-align: center; color: white; }
                        .header h1 { margin: 0; font-size: 28px; }
                        .content { padding: 30px; }
                        .info-row { display: flex; padding: 12px 0; border-bottom: 1px solid #eee; }
                        .info-label { font-weight: bold; width: 150px; color: #666; }
                        .info-value { color: #333; }
                        .qr-section { text-align: center; margin: 30px 0; padding: 20px; background: #f9f9f9; border-radius: 10px; }
                        .qr-section img { width: 220px; height: 220px; border: 3px solid #667eea; border-radius: 10px; padding: 10px; background: white; }
                        .footer { background: #f9f9f9; padding: 20px; text-align: center; color: #666; font-size: 12px; }
                        .highlight { color: #667eea; font-weight: bold; font-size: 18px; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h1>🎬 Đặt Vé Thành Công!</h1>
                            <p>Mã đặt vé: <strong>#%s</strong></p>
                        </div>
                        <div class="content">
                            <h2 style="color: #667eea; margin-top: 0;">Thông tin vé của bạn</h2>
                            <div class="info-row">
                                <div class="info-label">Phim:</div>
                                <div class="info-value"><strong>%s</strong></div>
                            </div>
                            <div class="info-row">
                                <div class="info-label">Rạp:</div>
                                <div class="info-value">%s</div>
                            </div>
                            <div class="info-row">
                                <div class="info-label">Phòng:</div>
                                <div class="info-value">%s</div>
                            </div>
                            <div class="info-row">
                                <div class="info-label">Suất chiếu:</div>
                                <div class="info-value">%s</div>
                            </div>
                            <div class="info-row">
                                <div class="info-label">Ghế:</div>
                                <div class="info-value"><strong>%s</strong></div>
                            </div>
                            <div class="info-row" style="border-bottom: none;">
                                <div class="info-label">Tổng thanh toán:</div>
                                <div class="info-value"><span class="highlight">%s VNĐ</span></div>
                            </div>
                            
                            <div class="qr-section">
                                <h3 style="color: #667eea; margin-top: 0;">Mã QR vào rạp</h3>
                                <p>Vui lòng xuất trình mã QR này tại quầy khi đến rạp</p>
                                <img src="cid:qrCode" alt="QR Code vé xem phim" style="display: block; margin: 20px auto;" />
                                <p style="color: #999; font-size: 12px; margin-top: 15px;">
                                    Nếu không thấy mã QR, vui lòng kiểm tra phần đính kèm hoặc liên hệ hotline: 1900-xxxx
                                </p>
                            </div>
                        </div>
                        <div class="footer">
                            <p><strong>Lưu ý quan trọng:</strong></p>
                            <p>• Vui lòng đến rạp trước 15 phút<br>
                            • Xuất trình mã QR tại quầy để nhận vé<br>
                            • Không chia sẻ mã QR này cho người khác</p>
                            <p style="margin-top: 20px;">Cảm ơn bạn đã sử dụng dịch vụ của CinemaGo! 🎉</p>
                        </div>
                    </div>
                </body>
                </html>
                """.formatted(
                booking.getId(),
                showtime.getMovieAvailableFormat() != null && showtime.getMovieAvailableFormat().getMovie() != null
                        ? showtime.getMovieAvailableFormat().getMovie().getTitle()
                        : "Phim",
                showtime.getRoom() != null && showtime.getRoom().getCinema() != null
                        ? showtime.getRoom().getCinema().getName()
                        : "",
                showtime.getRoom() != null ? showtime.getRoom().getName() : "",
                showtime.getStartTime(),
                String.join(", ", seatCodes),
                formatCurrency(totalPrice)
        );

        emailService.sendHtmlEmailWithInline(
                booking.getCustomerEmail(),
                "Xác nhận đặt vé #" + booking.getId(),
                html,
                "qrCode",
                qrBytes,
                "image/png"
        );
    }

    private byte[] generateQrBytes(String content) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, 220, 220);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | java.io.IOException e) {
            throw new RuntimeException("Không thể tạo mã QR", e);
        }
    }

    private String formatCurrency(BigDecimal amount) {
        if (amount == null) return "0";
        DecimalFormat df = new DecimalFormat("#,###");
        return df.format(amount);
    }

    /**
     * Refresh authentication principal to update user information in session
     * This ensures the navbar displays updated points after payment
     */
    private void refreshUserAuthentication(String username) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails) {
                CustomUserDetails currentPrincipal = (CustomUserDetails) authentication.getPrincipal();
                // Only refresh if it's the same user
                if (currentPrincipal.getUsername().equals(username)) {
                    // Load fresh user from database
                    User freshUser = userService.getByUsername(username);
                    // Create new principal with updated user data
                    CustomUserDetails newPrincipal = new CustomUserDetails(freshUser);
                    // Create new authentication token
                    UsernamePasswordAuthenticationToken newAuth = new UsernamePasswordAuthenticationToken(
                            newPrincipal,
                            authentication.getCredentials(),
                            newPrincipal.getAuthorities()
                    );
                    // Update security context
                    SecurityContextHolder.getContext().setAuthentication(newAuth);
                }
            }
        } catch (Exception e) {
            // Log error but don't fail the transaction
            // Points are already saved in database, user can see updated points after next login
        }
    }

}