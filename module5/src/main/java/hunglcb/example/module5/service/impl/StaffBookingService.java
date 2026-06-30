package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.dto.request.CreateBookingRequest;
import hunglcb.example.module5.dto.response.*;
import hunglcb.example.module5.entity.*;
import hunglcb.example.module5.enums.BookingStatus;
import hunglcb.example.module5.enums.PaymentStatus;
import hunglcb.example.module5.enums.PointTransactionType;
import hunglcb.example.module5.enums.PromotionCodeStatus;
import hunglcb.example.module5.repository.*;
import hunglcb.example.module5.service.IStaffBookingService;
import hunglcb.example.module5.service.PromotionCodeService;
import hunglcb.example.module5.service.SePayService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class StaffBookingService implements IStaffBookingService {
    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private BookingRepository bookingRepository;
    
    @Autowired
    private hunglcb.example.module5.repository.PendingPaymentRepository pendingPaymentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PointHistoryRepository pointHistoryRepository;

    @Autowired
    private BookingPromotionCodeRepository bookingPromotionCodeRepository;

    @Autowired
    private PromotionCodeRepository promotionCodeRepository;

    private final PromotionCodeService promotionCodeServiceService;
    private final SePayService sePayService;

    public StaffBookingService(PromotionCodeService promotionService, PromotionCodeService promotionCodeServiceService, SePayService sePayService) {
        this.promotionCodeServiceService = promotionCodeServiceService;
        this.sePayService = sePayService;
    }


    public List<SeatDTO> getSeatsForShowtime(Integer showtimeId) {
        Showtime showtime = showtimeRepository.findByIdWithDetails(showtimeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy suất chiếu"));

        // Lấy tất cả ghế active
        List<Seat> seats = seatRepository.findActiveSeatsOrderedByRoomId(
                showtime.getRoom().getId()
        );

        // Lấy ID ghế đã bán (chỉ CONFIRMED)
        List<Integer> bookedSeatIds = ticketRepository
                .findBookedSeatIdsByShowtimeId(showtimeId);
        Set<Integer> bookedSet = new HashSet<>(bookedSeatIds);
        
        // Lấy ghế đang pending (chưa expired)
        Set<String> pendingSeatCodes = getPendingSeatCodes(showtimeId, showtime.getRoom().getId());

        // Convert sang DTO
        return seats.stream().map(seat -> {
            SeatDTO dto = new SeatDTO();
            dto.setId(seat.getId());
            String seatCode = seat.getRowName() + seat.getSeatNumber();
            dto.setSeatCode(seatCode);
            dto.setRowName(seat.getRowName());
            dto.setSeatNumber(seat.getSeatNumber());
            dto.setSeatTypeName(seat.getSeatType().getName());

            // Tính giá ghế
            BigDecimal seatPrice = calculateSeatPrice(showtime, seat);
            dto.setSeatPrice(seatPrice);

            // Trạng thái: booked (đã bán) hoặc pending (đang chờ thanh toán) hoặc available
            if (bookedSet.contains(seat.getId())) {
                dto.setStatus("booked");
            } else if (pendingSeatCodes.contains(seatCode.toUpperCase())) {
                dto.setStatus("booked"); // Cũng hiển thị là booked để không cho chọn
            } else {
                dto.setStatus("available");
            }

            return dto;
        }).collect(Collectors.toList());
    }
    
    private Set<String> getPendingSeatCodes(Integer showtimeId, Integer roomId) {
        // Lấy pending payments chưa expired
        List<hunglcb.example.module5.entity.PendingPayment> pendingPayments = 
            pendingPaymentRepository.findByShowtimeIdAndStatusAndExpiresAtAfter(
                showtimeId, "PENDING", java.time.LocalDateTime.now());
        
        Set<String> pendingSeatCodes = new HashSet<>();
        for (hunglcb.example.module5.entity.PendingPayment payment : pendingPayments) {
            if (payment.getSeats() != null && !payment.getSeats().isEmpty()) {
                String[] codes = payment.getSeats().split(",");
                for (String code : codes) {
                    pendingSeatCodes.add(code.trim().toUpperCase());
                }
            }
        }
        
        return pendingSeatCodes;
    }

    /**
     * Tính giá ghế = basePrice + các surcharge
     */
    private BigDecimal calculateSeatPrice(Showtime showtime, Seat seat) {
        return showtime.getBasePrice()
                .add(showtime.getCopiedDaySurcharge())
                .add(showtime.getCopiedFormatSurcharge())
                .add(seat.getSeatType().getSurchargePrice());
    }

    /**
     * Lấy thông tin suất chiếu
     */
    public ShowtimeDetailDTO getShowtimeDetail(Integer showtimeId) {
        Showtime showtime = showtimeRepository.findByIdWithDetails(showtimeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy suất chiếu"));

        ShowtimeDetailDTO dto = new ShowtimeDetailDTO();
        dto.setId(showtime.getId());
        dto.setStartTime(showtime.getStartTime());
        dto.setEndTime(showtime.getEndTime());
        dto.setBasePrice(showtime.getBasePrice());
        dto.setCopiedDaySurcharge(showtime.getCopiedDaySurcharge());
        dto.setCopiedFormatSurcharge(showtime.getCopiedFormatSurcharge());
        dto.setActive(showtime.getActive());

        // Map Movie
        Movie movie = showtime.getMovieAvailableFormat().getMovie();
        dto.setMovieTitle(movie.getTitle());
        dto.setPosterUrl(movie.getPosterUrl());
        dto.setMovie(mapToMovieDTO(movie));

        // Map Room
        dto.setRoom(mapToRoomDTO(showtime.getRoom()));

        // Format name
        dto.setFormatName(showtime.getMovieAvailableFormat().getFormat().getName());

        // Map DayType
        dto.setDayType(mapToDayTypeDTO(showtime.getDayType()));

        return dto;
    }

    private MovieDTO mapToMovieDTO(Movie movie) {
        MovieDTO dto = new MovieDTO();
        dto.setId(movie.getId());
        dto.setTitle(movie.getTitle());
        dto.setDirector(movie.getDirector());
        dto.setActor(movie.getActor());
        dto.setDurationMinutes(movie.getDurationMinutes());
        dto.setPosterUrl(movie.getPosterUrl());
        return dto;
    }

    private RoomDTO mapToRoomDTO(Room room) {
        RoomDTO dto = new RoomDTO();
        dto.setId(room.getId());
        dto.setName(room.getName());
        dto.setCapacity(room.getCapacity());

        // Map Cinema nếu có
        if (room.getCinema() != null) {
            dto.setCinema(mapToCinemaDTO(room.getCinema()));
        }

        return dto;
    }

    private CinemaDTO mapToCinemaDTO(Cinema cinema) {
        CinemaDTO dto = new CinemaDTO();
        dto.setId(cinema.getId());
        dto.setName(cinema.getName());
        dto.setAddress(cinema.getAddress());
        dto.setHotline(cinema.getHotline());
        return dto;
    }

    private DayTypeDTO mapToDayTypeDTO(DayType dayType) {
        DayTypeDTO dto = new DayTypeDTO();
        dto.setId(dayType.getId());
        dto.setName(dayType.getName());
        dto.setDescription(dayType.getDescription());
        dto.setSurchargePrice(dayType.getSurchargePrice());
        return dto;
    }

    @Transactional
    public Booking createBooking(CreateBookingRequest req, Staff staff) {

        // ===== 1. USER / GUEST =====
        User user = null;
        String customerName;
        String customerEmail;
        String customerPhone;

        if (req.getMembershipCode() != null && !req.getMembershipCode().isBlank()) {

            user = userRepository.findByMembershipCode(req.getMembershipCode())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thành viên"));

            customerName = user.getFullName();
            customerEmail = user.getEmail();
            customerPhone = user.getPhone();

        } else {
            customerName = req.getCustomerName();
            customerEmail = req.getCustomerEmail();
            customerPhone = req.getCustomerPhone();
        }

        // ===== 2. STATUS =====
        BookingStatus status = switch (req.getPaymentMethod()) {
            case CASH, POINT -> BookingStatus.CONFIRMED;
            case SEPAY -> BookingStatus.PENDING;
        };

        // ===== 3. GIÁ GỐC =====
        BigDecimal totalPrice = calculateTotal(
                req.getShowtimeId(),
                req.getSeatIds()
        );

        // ===== 4. PROMO =====
        PromotionCode promotionCode = null;
        BigDecimal discountAmount = BigDecimal.ZERO;

        if (req.getPromoCode() != null && !req.getPromoCode().isBlank()) {

            if (user == null) {
                throw new IllegalArgumentException("Chỉ thành viên mới được dùng mã giảm giá");
            }

            promotionCode = promotionCodeServiceService
                    .validateUsable(req.getPromoCode(), user);

            discountAmount = promotionCodeServiceService
                    .calculateDiscount(totalPrice, promotionCode.getCampaign());

            totalPrice = totalPrice.subtract(discountAmount);

            if (totalPrice.compareTo(BigDecimal.ZERO) < 0) {
                totalPrice = BigDecimal.ZERO;
            }
        }

        // ===== 5. TẠO BOOKING =====
        Booking booking = Booking.builder()
                .user(user)
                .staff(staff)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .customerPhone(customerPhone)
                .bookingDate(LocalDateTime.now())
                .totalPrice(totalPrice)
                .status(status)
                .paymentMethod(req.getPaymentMethod())
                .build();

        // 🔥 QUAN TRỌNG
        bookingRepository.saveAndFlush(booking);

        // ===== 6. BOOKING_PROMOTION_CODE =====
        if (promotionCode != null) {

            BookingPromotionCodeId id =
                    new BookingPromotionCodeId(
                            booking.getId(),
                            promotionCode.getId()
                    );

            bookingPromotionCodeRepository.save(
                    BookingPromotionCode.builder()
                            .id(id)
                            .booking(booking)
                            .promotionCode(promotionCode)
                            .discountAmount(discountAmount)
                            .build()
            );

            promotionCode.setStatus(PromotionCodeStatus.USED);
            promotionCode.setUsedByUser(user);
            promotionCode.setUsedAt(LocalDateTime.now());

            promotionCodeRepository.save(promotionCode);
        }

        // ===== 7. TICKET =====
        createTickets(req.getShowtimeId(), req.getSeatIds(), booking);

        // ===== 8. PAYMENT =====
        switch (req.getPaymentMethod()) {

            case CASH -> {
                // ✅ CỘNG ĐIỂM LOYALTY
                if (user != null) {
                    earnPoint(user, booking);
                    createPaymentForNonSePay(booking);
                }
            }

            case SEPAY -> createPayment(booking);

            case POINT -> {
                if (user == null) {
                    throw new IllegalArgumentException("Đổi điểm yêu cầu thành viên");
                }
                deductPoints(user, booking);
                createPaymentForNonSePay(booking);
            }
        }

        return booking;
    }


    @Override
    public Page<BookingDetailDTO> getAllBookings(Pageable pageable) {
        return bookingRepository.findAllBookings(pageable);
    }

    @Override
    public Page<BookingDetailDTO> searchBookings(String keyword, Pageable pageable) {
        String search = (keyword == null || keyword.isBlank())
                ? null
                : "%" + keyword.trim() + "%";

        return bookingRepository.searchBookings(search, pageable);
    }

    private void createTickets(
            Integer showtimeId,
            List<Integer> seatIds,
            Booking booking
    ) {
        // 1️⃣ Lấy suất chiếu
        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("Suất chiếu không tồn tại"));

        BigDecimal basePrice = showtime.getBasePrice();

        // 2️⃣ Lấy danh sách ghế
        List<Seat> seats = seatRepository.findAllById(seatIds);

        if (seats.size() != seatIds.size()) {
            throw new IllegalArgumentException("Có ghế không tồn tại");
        }

        // 3️⃣ Tạo ticket cho từng ghế
        for (Seat seat : seats) {

            BigDecimal extra = BigDecimal.ZERO;
            if (seat.getSeatType() != null && seat.getSeatType().getSurchargePrice() != null) {
                extra = seat.getSeatType().getSurchargePrice();
            }

            BigDecimal ticketPrice = basePrice.add(extra);

            Ticket ticket = Ticket.builder()
                    .booking(booking)
                    .showtime(showtime)
                    .seat(seat)
                    .price(ticketPrice)   // ✅ FIX LỖI SQL price null
                    .scanned(false)
                    .build();

            ticketRepository.save(ticket);
        }
    }

    public Payment createPayment(Booking booking) {

        String transactionCode = "PAY-" + booking.getId();

        Payment payment = Payment.builder()
                .booking(booking)
                .transactionCode(transactionCode)
                .amount(booking.getTotalPrice())
                .status(PaymentStatus.PENDING)
                .build();

        paymentRepository.save(payment);

        SePayResponse qrResponse = sePayService.createPaymentQR(
                transactionCode,
                booking.getTotalPrice().intValue(),
                "Thanh toan ve xem phim"
        );

        payment.setPaymentUrl(qrResponse.getData().getQr());
        return paymentRepository.save(payment);
    }


    private void createPaymentForNonSePay(Booking booking) {
        PaymentStatus status = switch (booking.getPaymentMethod()) {
            case CASH, POINT -> PaymentStatus.SUCCESS;
            default -> PaymentStatus.PENDING;
        };

        Payment payment = Payment.builder()
                .booking(booking)
                .transactionCode("PAY-" + booking.getId())
                .amount(booking.getTotalPrice())
                .status(status)
                .build();

        paymentRepository.save(payment);
    }


    private void deductPoints(User user, Booking booking) {

        int requiredPoints = booking.getTotalPrice().intValue();

        if (user.getLoyaltyPoints() < requiredPoints) {
            throw new IllegalArgumentException("Không đủ điểm");
        }

        // 1️⃣ Trừ điểm user
        user.setLoyaltyPoints(user.getLoyaltyPoints() - requiredPoints);

        // 2️⃣ Đổi điểm → không thu tiền
        booking.setTotalPrice(BigDecimal.ZERO);

        // 3️⃣ Lưu lịch sử đổi điểm
        PointHistory history = PointHistory.builder()
                .user(user)
                .booking(booking)
                .pointsAmount(-requiredPoints)
                .type(PointTransactionType.REDEEM)
                .description("Đổi điểm mua vé - Booking #" + booking.getId())
                .createdAt(LocalDateTime.now())
                .build();

        pointHistoryRepository.save(history);
    }


    public BigDecimal calculateTotal(Integer showtimeId, List<Integer> seatIds) {

        if (seatIds == null || seatIds.isEmpty()) {
            throw new IllegalArgumentException("Danh sách ghế không hợp lệ");
        }

        // check showtime tồn tại
        showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("Suất chiếu không tồn tại"));

        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("Suất chiếu không tồn tại"));

        BigDecimal basePrice = showtime.getBasePrice();

        return seatRepository.findAllById(seatIds)
                .stream()
                .map(seat -> {
                    SeatType seatType = seat.getSeatType();

                    BigDecimal extra = seatType != null && seatType.getSurchargePrice() != null
                            ? seatType.getSurchargePrice()
                            : BigDecimal.ZERO;

                    return basePrice.add(extra);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calculateTotalBySeatIds(Integer showtimeId, List<Integer> seatIds) {

        if (seatIds == null || seatIds.isEmpty()) {
            throw new IllegalArgumentException("Danh sách ghế không hợp lệ");
        }

        Showtime showtime = showtimeRepository.findById(showtimeId)
                .orElseThrow(() -> new IllegalArgumentException("Suất chiếu không tồn tại"));

        BigDecimal basePrice = showtime.getBasePrice();

        return seatRepository.findAllById(seatIds)
                .stream()
                .map(seat -> {
                    SeatType seatType = seat.getSeatType();
                    BigDecimal extra = seatType != null && seatType.getSurchargePrice() != null
                            ? seatType.getSurchargePrice()
                            : BigDecimal.ZERO;
                    return basePrice.add(extra);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void earnPoint(User user, Booking booking) {

        int point = booking.getTotalPrice().intValue();

        // 1️⃣ cộng điểm
        user.setLoyaltyPoints(user.getLoyaltyPoints() + point);
        userRepository.save(user);

        // 2️⃣ ghi lịch sử
        pointHistoryRepository.save(
                PointHistory.builder()
                        .user(user)
                        .booking(booking)
                        .pointsAmount(point)
                        .type(PointTransactionType.EARN) // ✅ QUAN TRỌNG
                        .description("Tích điểm đơn hàng #" + booking.getId())
                        .createdAt(LocalDateTime.now())
                        .build()
        );
    }
}