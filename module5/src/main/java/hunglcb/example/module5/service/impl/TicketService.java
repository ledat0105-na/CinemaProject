package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.dto.response.SeatDTO;
import hunglcb.example.module5.dto.response.TicketInfoDTO;
import hunglcb.example.module5.entity.*;
import hunglcb.example.module5.repository.*;
import hunglcb.example.module5.service.ITicketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class TicketService implements ITicketService {
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ShowtimeRepository showtimeRepository;
    @Autowired private MovieRepository movieRepository;
    @Autowired private SeatRepository seatRepository;
    @Autowired private PromotionCodeRepository promotionCodeRepository;
    @Autowired private PromotionCampaignRepository promotionCampaignRepository;
    @Autowired private PointHistoryRepository pointHistoryRepository;
    @Autowired private TicketRepository ticketRepository;

    @Override
    public TicketInfoDTO getTicketInfo(Integer bookingId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        // ===== CUSTOMER =====
        String customerName = booking.getCustomerName();
        String customerPhone = booking.getCustomerPhone();
        String customerEmail = booking.getCustomerEmail();

        // ===== SHOWTIME =====
        Ticket firstTicket = booking.getTickets().get(0);
        Showtime showtime = firstTicket.getShowtime();
        Movie movie = showtime.getMovie();

        // ===== SEATS =====
        List<SeatDTO> seats = seatRepository.findSeatsByBookingId(bookingId);

        // ===== SUBTOTAL =====
        BigDecimal subtotal = seats.stream()
                .map(SeatDTO::getSeatPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // ===== DISCOUNT =====
        BigDecimal discountTotal = BigDecimal.ZERO;
        if (booking.getBookingPromotionCodes() != null &&
                !booking.getBookingPromotionCodes().isEmpty()) {

            discountTotal = booking.getBookingPromotionCodes().stream()
                    .map(BookingPromotionCode::getDiscountAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        // ===== POINTS REDEEMED (🔥 PHẦN BỊ THIẾU) =====
        Integer pointsRedeemed =
                pointHistoryRepository.getRedeemedPoints(Long.valueOf(bookingId));

        if (pointsRedeemed == null) {
            pointsRedeemed = 0;
        }

        // ===== FINAL TOTAL =====
        BigDecimal finalTotal = subtotal.subtract(discountTotal);

        // ===== END TIME (🔥 QUAN TRỌNG) =====
        LocalDateTime startTime = showtime.getStartTime();
        LocalDateTime endTime = showtime.getEndTime();

        boolean scanned = booking.getTickets().stream()
                .allMatch(t -> Boolean.TRUE.equals(t.getScanned()));

        return TicketInfoDTO.builder()
                .bookingId(bookingId)
                .customerName(customerName)
                .customerPhone(customerPhone)
                .customerEmail(customerEmail)
                .movieTitle(movie.getTitle())
                .posterUrl(movie.getPosterUrl())
                .startTime(showtime.getStartTime())
                .roomName(showtime.getRoom().getName())
                .seats(seats)
                .subtotal(subtotal)
                .discount(discountTotal)
                .pointsRedeemed(pointsRedeemed) // ✅ BẮT BUỘC
                .total(finalTotal)
                .startTime(startTime)
                .endTime(endTime)
                .scanned(scanned)
                .build();
    }

    @Override
    public void printAllTicketsByBooking(Integer bookingId) {

        int updated = ticketRepository.markAllScannedByBooking(bookingId);

        if (updated == 0) {
            throw new RuntimeException("Không có vé nào để in hoặc vé đã được in trước đó");
        }
    }

}
