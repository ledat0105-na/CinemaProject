package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.request.CreateBookingRequest;
import hunglcb.example.module5.dto.response.BookingDetailDTO;
import hunglcb.example.module5.dto.response.SePayResponse;
import hunglcb.example.module5.dto.response.SeatDTO;
import hunglcb.example.module5.dto.response.ShowtimeDetailDTO;
import hunglcb.example.module5.entity.*;
import hunglcb.example.module5.enums.BookingStatus;
import hunglcb.example.module5.enums.PaymentMethod;
import hunglcb.example.module5.enums.PaymentStatus;
import hunglcb.example.module5.repository.*;
import hunglcb.example.module5.security.CustomUserDetails;
import hunglcb.example.module5.service.PromotionCodeService;
import hunglcb.example.module5.service.PromotionService;
import hunglcb.example.module5.service.StaffService;
import hunglcb.example.module5.service.impl.*;
import hunglcb.example.module5.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/staff/booking")
public class StaffBookingController {

    @Autowired
    private UserService userService;

    @Autowired
    private PromotionCodeService promotionCodeService;

    @Autowired
    private SeatService seatService;

    @Autowired
    private PromotionService promotionService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PendingPaymentRepository pendingPaymentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SeatRepository seatRepository;

    @Autowired
    private SePayServiceImpl sePayService;
    @Autowired
    private StaffBookingService staffBookingService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private StaffService staffService;


    @GetMapping("/seats/{showtimeId}")
    public String showSeatSelection(
            @PathVariable Integer showtimeId,
            Model model) {
        try {
            // Lấy danh sách ghế
            List<SeatDTO> seats = staffBookingService.getSeatsForShowtime(showtimeId);

            // Lấy thông tin suất chiếu
            ShowtimeDetailDTO showtimeDetail = staffBookingService.getShowtimeDetail(showtimeId);

            // Nhóm ghế theo hàng
            Map<String, List<SeatDTO>> seatsByRow = seats.stream()
                    .collect(Collectors.groupingBy(SeatDTO::getRowName));

            // Danh sách hàng (sorted)
            List<String> rows = seats.stream()
                    .map(SeatDTO::getRowName)
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());

            model.addAttribute("seats", seats);
            model.addAttribute("seatsByRow", seatsByRow);
            model.addAttribute("showtime", showtimeDetail);
            model.addAttribute("rows", rows);

            return "staff/seat-selection";

        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "error";
        }
    }

    @PostMapping("/create")
    @ResponseBody
    public ResponseEntity<?> createBooking(
            @RequestBody CreateBookingRequest request,
            Principal principal
    ) {
        try {
            Staff mockStaff = new Staff();
            mockStaff.setId(1);

            Staff staff = staffService.getCurrentStaff(principal);

            // 1️⃣ Tạo booking (GIỮ NGUYÊN)
            Booking booking = staffBookingService.createBooking(request, staff);

            if (request.getPromoCode() != null && !request.getPromoCode().trim().isEmpty()) {
                try {
                    // Lấy userId từ membershipCode
                    Integer userId = userService.getUserIdByMembershipCode(
                            request.getMembershipCode()
                    );

                    // Áp dụng mã giảm giá
                    promotionCodeService.applyPromotionCode(
                            booking.getId(),
                            request.getPromoCode().trim(),
                            userId
                    );

                } catch (Exception e) {
                    // Log lỗi nhưng vẫn tiếp tục (không block booking)
                    System.err.println("⚠️ Lỗi áp dụng mã giảm giá: " + e.getMessage());
                }
            }

            // 2️⃣ NẾU SEPAY → tạo payment + QR
            if (request.getPaymentMethod() == PaymentMethod.SEPAY) {

                Payment payment = staffBookingService.createPayment(booking);

                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "bookingId", booking.getId(),
                        "paymentId", payment.getId(),
                        "redirect", "/staff/booking/payment/" + payment.getId()
                ));
            }

            // 3️⃣ CASH / POINT → GIỮ NGUYÊN
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "bookingId", booking.getId(),
                    "message", "Đặt vé thành công!"
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }




    @GetMapping("/payment")
    public String showPaymentPage(
            @RequestParam Integer showtimeId,
            @RequestParam(name = "seatIds") List<Integer> seatIds,
            Model model
    ) {
        // 1️⃣ Validate ghế
        if (seatIds == null || seatIds.isEmpty()) {
            throw new IllegalArgumentException("Danh sách ghế không hợp lệ");
        }

        // 2️⃣ Lấy thông tin suất chiếu
        ShowtimeDetailDTO showtime = staffBookingService.getShowtimeDetail(showtimeId);

        // 3️⃣ Tính tổng tiền (base price + extra seat type)
        BigDecimal total = staffBookingService.calculateTotalBySeatIds(showtimeId, seatIds);

        // 4️⃣ Convert seatIds → tên ghế (A1, A2...)
        List<String> seatNames = seatService.getSeatNamesByIds(seatIds);

        // 5️⃣ Đẩy dữ liệu sang FE
        model.addAttribute("showtime", showtime);
        model.addAttribute("seatIds", seatIds);              // 👈 dùng cho JS submit
        model.addAttribute("selectedSeats", seatNames);      // 👈 hiển thị
        model.addAttribute("totalPrice", total.intValue());  // 👈 dùng cho Thymeleaf + JS

        return "staff/payment1";
    }


    @GetMapping("/check-member")
    @ResponseBody
    public Map<String, Object> checkMember(@RequestParam String memberCode) {

        User member = userService.getUserByMembershipCode(memberCode);

        Map<String, Object> result = new HashMap<>();

        if (member == null) {
            result.put("found", false);
            result.put("message", "Không tìm thấy thành viên!");
            return result;
        }

        result.put("found", true);
        result.put("membershipCode", member.getMembershipCode());
        result.put("name", member.getFullName() == null ? "" : member.getFullName());
        result.put("points", member.getLoyaltyPoints() == null ? 0 : member.getLoyaltyPoints());
        result.put("phone", member.getPhone() == null ? "" : member.getPhone());

        return result;
    }

    @GetMapping("/check-promo")
    @ResponseBody
    public ResponseEntity<?> checkPromo(
            @RequestParam("code") String code,
            @RequestParam("total") Double total
    ) {
        try {
            double finalPrice = promotionCodeService.checkAndCalculate(code, total);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "finalPrice", finalPrice
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", e.getMessage()
            ));
        }
    }

    @GetMapping("/bookings")
    public String listBookings(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            Model model) {

        Pageable pageable = PageRequest.of(page, size);

        Page<BookingDetailDTO> bookingPage =
                staffBookingService.searchBookings(keyword, pageable);

        model.addAttribute("bookings", bookingPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", bookingPage.getTotalPages());
        model.addAttribute("keyword", keyword);

        return "staff/bookings";
    }

    @PostMapping("/apply-promotion")
    public String applyPromotionCode(
            @RequestParam Integer bookingId,
            @RequestParam String code,
            @RequestParam String membershipCode,
            RedirectAttributes redirectAttributes
    ) {

        try {
            // 1️⃣ Lấy userId từ membershipCode
            Integer userId = userService
                    .getUserIdByMembershipCode(membershipCode.trim());

            // 2️⃣ Áp mã giảm giá
            promotionCodeService.applyPromotionCode(
                    bookingId,
                    code.trim(),
                    userId
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Áp dụng mã giảm giá thành công"
            );

        } catch (Exception e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/staff/payment/" + bookingId;
    }

    @GetMapping("/payment/check/{paymentId}")
    @ResponseBody
    public Map<String, Object> checkPayment(@PathVariable Integer paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment không tồn tại"));

        return Map.of(
                "status", payment.getStatus().name(), // PENDING, SUCCESS, FAILED...
                "bookingId", payment.getBooking().getId()
        );
    }

    @GetMapping("/payment/{pendingPaymentId}")
    public String paymentPage(
            @PathVariable Integer pendingPaymentId,
            Model model
    ) {

        PendingPayment payment = pendingPaymentRepository.findById(Long.valueOf(pendingPaymentId))
                .orElseThrow(() -> new RuntimeException("Payment không tồn tại"));

        model.addAttribute("payment", payment);
        return "redirect:/staff/booking/payment";
    }

    @PostMapping("/confirm/checkout")
    public String checkout(
            @RequestParam Integer showtimeId,
            @RequestParam(name = "seatIds") String seatIdsRaw,
            @RequestParam BigDecimal totalPrice,
            @RequestParam(name = "promoCode", required = false) String promoCode,
            @RequestParam(name = "membershipCode", required = false) String membershipCode,
            @RequestParam(name = "method", defaultValue = "SEPAY") PaymentMethod method,
            RedirectAttributes redirectAttributes,
            Model model
    ) {

        /* ================== 1️⃣ Parse seatIds ================== */
        List<Integer> seatIds = Arrays.stream(seatIdsRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .toList();

        if (seatIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Danh sách ghế không hợp lệ.");
            return redirectToPayment(redirectAttributes, showtimeId, seatIdsRaw);
        }

        /* ================== 2️⃣ Re-calc total (KHÔNG tin FE) ================== */
        BigDecimal rawTotal = totalPrice != null ? totalPrice : BigDecimal.ZERO;
        BigDecimal payableTotal =
                staffBookingService.calculateTotalBySeatIds(showtimeId, seatIds);

        try {
            payableTotal = promotionCodeService.applyPromoForBooking(
                    promoCode,
                    membershipCode,
                    payableTotal
            );
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return redirectToPayment(redirectAttributes, showtimeId, seatIdsRaw);
        }


        /* ================== 4️⃣ SePay ================== */
        if (method == PaymentMethod.SEPAY) {

            User user = null;
            if (membershipCode != null && !membershipCode.isBlank()) {
                user = userRepository
                        .findByMembershipCode(membershipCode.trim())
                        .orElseThrow(() ->
                                new RuntimeException("Không tìm thấy khách hàng với mã thành viên"));
            }

            String orderId = "ORDER" + System.currentTimeMillis();

            List<Seat> seats = seatRepository.findAllById(seatIds);

            if (seats.size() != seatIds.size()) {
                redirectAttributes.addFlashAttribute("error", "Một số ghế không tồn tại.");
                return redirectToPayment(redirectAttributes, showtimeId, seatIdsRaw);
            }

            String seatCodes = seats.stream()
                    .map(seat -> seat.getRowName() + seat.getSeatNumber())
                    .collect(Collectors.joining(","));

            PendingPayment pendingPayment = PendingPayment.builder()
                    .orderId(orderId)
                    .showtimeId(showtimeId)
                    .seats(seatCodes)   // ✅ LƯU seatIds
                    .totalPrice(payableTotal)
                    .promoCode(promoCode)
                    .user(user)            // ✅ GIỮ userId
                    .paymentMethod(PaymentMethod.SEPAY)
                    .promoFinalized(false)
                    .status("PENDING")
                    .build();

            pendingPaymentRepository.save(pendingPayment);

            SePayResponse qrResponse = sePayService.createPaymentQR(
                    orderId,
                    payableTotal.intValue(),
                    "Thanh toan ve xem phim"
            );

            model.addAttribute("qrCode", qrResponse.getData().getQr());
            model.addAttribute("amount", payableTotal);
            model.addAttribute("orderId", orderId);
            return "staff/sepay";
        }

        return redirectToPayment(redirectAttributes, showtimeId, seatIdsRaw);
    }

    private String redirectToPayment(
            RedirectAttributes redirectAttributes,
            Integer showtimeId,
            String seatIdsRaw
    ) {
        redirectAttributes.addAttribute("showtimeId", showtimeId);
        redirectAttributes.addAttribute("seatIds", seatIdsRaw);
        return "redirect:/staff/booking/payment";
    }


}
