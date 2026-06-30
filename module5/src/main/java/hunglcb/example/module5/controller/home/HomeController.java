package hunglcb.example.module5.controller.home;

import hunglcb.example.module5.dto.request.MovieShowtimeDTO;
import hunglcb.example.module5.dto.response.MovieDTO;
import hunglcb.example.module5.dto.response.ShowtimeDetailDTO;
import hunglcb.example.module5.entity.Seat;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.enums.MovieStatus;
import hunglcb.example.module5.enums.PaymentMethod;
import hunglcb.example.module5.repository.TicketRepository;
import hunglcb.example.module5.security.CustomUserDetails;
import hunglcb.example.module5.repository.SeatRepository;
import hunglcb.example.module5.service.ICinemaService;
import hunglcb.example.module5.service.IMovieService;
import hunglcb.example.module5.service.IShowtimeService;
import hunglcb.example.module5.service.PromotionCodeService;
import hunglcb.example.module5.service.impl.BookingCheckoutService;
import hunglcb.example.module5.service.ShowtimeService;
import hunglcb.example.module5.service.UserService;
import hunglcb.example.module5.service.SePayService;
import hunglcb.example.module5.dto.response.SePayResponse;
import hunglcb.example.module5.entity.PendingPayment;
import hunglcb.example.module5.repository.PendingPaymentRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class HomeController {

    @Autowired
    private IMovieService movieService;
    @Autowired
    private ICinemaService cinemaService;
    @Autowired
    private IShowtimeService showtimeService;
    @Autowired
    private ShowtimeService showtimeServicePublic;
    @Autowired
    private UserService userService;
    @Autowired
    private SeatRepository seatRepository;
    @Autowired
    private BookingCheckoutService bookingCheckoutService;
    @Autowired
    private PromotionCodeService promotionCodeService;
    @Autowired
    private SePayService sePayService;
    @Autowired
    private PendingPaymentRepository pendingPaymentRepository;
    @Autowired
    private TicketRepository ticketRepository;

    @GetMapping("/check-role")
    public String checkRole(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal().equals("anonymousUser")) {
            return "redirect:/login";
        }

        var authorities = authentication.getAuthorities();

        boolean isAdmin = authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        boolean isStaff = authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));

        if (isAdmin) {
            return "redirect:/admin/movies";
        } else if (isStaff) {
            return "redirect:/staff/showtimes";
        } else {
            return "redirect:/";
        }
    }


    @GetMapping({"/", "/home"})
    public String home(
            @RequestParam(name = "movieId", required = false) Integer movieId,
            @RequestParam(name = "cinemaId", required = false) Integer cinemaId,
            @RequestParam(name = "showDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate showDate,
            @RequestParam(name = "showtimeId", required = false) Integer showtimeId,
            @RequestParam(name = "payment", required = false) String payment,
            @AuthenticationPrincipal CustomUserDetails currentUser,
            Model model
    ) {
        // Refresh authentication if user just completed payment
        if ("success".equals(payment) && currentUser != null) {
            refreshUserAuthentication(currentUser);
        }
        List<MovieDTO> nowShowing = movieService.getMoviesByStatus(MovieStatus.NOW_SHOWING);
        if (movieId != null) {
            nowShowing = nowShowing.stream()
                    .filter(m -> movieId.equals(m.getId()))
                    .toList();
        }
        model.addAttribute("nowShowingMovies", nowShowing);
        model.addAttribute("comingSoonMovies", movieService.getMoviesByStatus(MovieStatus.COMING_SOON));

        // dữ liệu cho filter (chỉ phim đang chiếu) - filter động theo lựa chọn
        model.addAttribute("filterMovies", movieService.getMoviesByStatus(MovieStatus.NOW_SHOWING));

        // Chỉ load rạp khi đã chọn phim
        if (movieId != null) {
            model.addAttribute("filterCinemas", cinemaService.getCinemasByMovieId(movieId));
        } else {
            model.addAttribute("filterCinemas", List.of());
        }

        // Chỉ load ngày khi đã chọn phim + rạp
        if (movieId != null && cinemaId != null) {
            model.addAttribute("filterDates", showtimeService.getShowDatesByMovieAndCinema(movieId, cinemaId));
        } else {
            model.addAttribute("filterDates", List.of());
        }

        // Chỉ load suất chiếu khi đã chọn phim + rạp + ngày
        if (movieId != null && cinemaId != null && showDate != null) {
            model.addAttribute("filterShowtimes", showtimeService.getShowtimesByMovieCinemaAndDate(movieId, cinemaId, showDate));
        } else {
            model.addAttribute("filterShowtimes", List.of());
        }

        // trạng thái filter để control enable/disable
        boolean hasMovieSelected = movieId != null;
        boolean hasCinemaSelected = hasMovieSelected && cinemaId != null;
        boolean hasDateSelected = hasCinemaSelected && showDate != null;

        model.addAttribute("selectedMovieId", movieId);
        model.addAttribute("selectedCinemaId", cinemaId);
        model.addAttribute("selectedShowDate", showDate);
        model.addAttribute("selectedShowtimeId", showtimeId);

        model.addAttribute("hasMovieSelected", hasMovieSelected);
        model.addAttribute("hasCinemaSelected", hasCinemaSelected);
        model.addAttribute("hasDateSelected", hasDateSelected);
        return "home/home";
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        MovieDTO movie = movieService.getMovieById(id);
        if (movie == null) {
            return "redirect:/home";
        }
        model.addAttribute("movie", movie);

        // Load showtimes grouped by cinema and date
        model.addAttribute("cinemaShowtimes", showtimeService.getShowtimesGroupedByCinemaAndDate(id));

        // Load coming soon movies
        model.addAttribute("comingSoonMovies", movieService.getMoviesByStatus(MovieStatus.COMING_SOON));

        return "home/detail";
    }

    @GetMapping("/booking")
    public String book(@RequestParam(name = "showtimeId", required = false) Integer showtimeId,
                       Model model) {
        if (showtimeId == null) {
            return "redirect:/home";
        }

        ShowtimeDetailDTO showtimeDetail = showtimeService.findShowtimeDetailById(showtimeId);
        Integer roomId = showtimeDetail.getRoom() != null ? showtimeDetail.getRoom().getId() : null;

        List<Seat> seats = roomId != null
                ? seatRepository.findActiveSeatsOrderedByRoomId(roomId)
                : List.of();
        
        // Lấy ghế đã bán
        Set<Integer> bookedSeatIds = ticketRepository.findBookedSeatIdsByShowtimeId(showtimeId)
                .stream().collect(Collectors.toSet());
        
        // Lấy ghế đang pending (chưa expired)
        Set<String> pendingSeatCodes = new HashSet<>();
        List<PendingPayment> pendingPayments = pendingPaymentRepository
                .findByShowtimeIdAndStatusAndExpiresAtAfter(showtimeId, "PENDING", LocalDateTime.now());
        for (PendingPayment payment : pendingPayments) {
            if (payment.getSeats() != null && !payment.getSeats().isEmpty()) {
                String[] codes = payment.getSeats().split(",");
                for (String code : codes) {
                    pendingSeatCodes.add(code.trim().toUpperCase());
                }
            }
        }

        Map<String, List<Seat>> seatRows = seats.stream()
                .sorted(Comparator.comparing(Seat::getRowName).thenComparing(Seat::getSeatNumber))
                .collect(Collectors.groupingBy(
                        Seat::getRowName,
                        TreeMap::new,
                        Collectors.toList()
                ));

        model.addAttribute("showtime", showtimeDetail);
        model.addAttribute("seatRows", seatRows);
        model.addAttribute("bookedSeatIds", bookedSeatIds);
        model.addAttribute("pendingSeatCodes", pendingSeatCodes);
        return "home/chair";
    }

    @GetMapping("/confirm")
    public String confirm(@RequestParam(name = "showtimeId") Integer showtimeId,
                          @RequestParam(name = "seats") String seats,
                          @RequestParam(name = "totalPrice", defaultValue = "0") BigDecimal totalPrice,
                          @RequestParam(name = "promoCode", required = false) String promoCode,
                          @AuthenticationPrincipal CustomUserDetails currentUser,
                          Model model) {

        ShowtimeDetailDTO showtime = showtimeService.findShowtimeDetailById(showtimeId);

        List<String> seatCodes = List.of(seats.split(","))
                .stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .sorted()
                .toList();

        int seatCount = seatCodes.size();

        User user = null;
        if (currentUser != null) {
            user = userService.findById(currentUser.getId())
                    .orElse(null);
        }

        int loyaltyPoints = user != null && user.getLoyaltyPoints() != null ? user.getLoyaltyPoints() : 0;

        BigDecimal rawTotal = totalPrice != null ? totalPrice : BigDecimal.ZERO;
        BigDecimal payableTotal = rawTotal;
        BigDecimal discountAmount = BigDecimal.ZERO;
        boolean hasPromo = promoCode != null && !promoCode.isBlank();
        boolean promoValid = false;
        String promoError = null;
        if (hasPromo) {
            // Sử dụng method checkCode với user context để kiểm tra ownership cho CLAIMED codes
            var promo = user != null 
                ? promotionCodeService.checkCode(promoCode.trim(), user)
                : promotionCodeService.checkCode(promoCode.trim());
            if (promo != null) {
                promoValid = true;
                double discounted = promotionCodeService.applyDiscount(promoCode.trim(), rawTotal.doubleValue());
                payableTotal = BigDecimal.valueOf(discounted).max(BigDecimal.ZERO);
                discountAmount = rawTotal.subtract(payableTotal);
            } else {
                hasPromo = false;
                promoError = "Mã khuyến mãi không hợp lệ hoặc đã được sử dụng.";
            }
        }

        boolean canRedeem = !hasPromo && payableTotal.intValue() > 0 && loyaltyPoints >= payableTotal.intValue();

        model.addAttribute("showtime", showtime);
        model.addAttribute("seatCodes", seatCodes);
        model.addAttribute("seatCount", seatCount);
        model.addAttribute("totalPrice", rawTotal);
        model.addAttribute("payableTotal", payableTotal);
        model.addAttribute("discountAmount", discountAmount);
        model.addAttribute("promoCode", promoCode);
        model.addAttribute("hasPromo", hasPromo);
        model.addAttribute("promoValid", promoValid);
        model.addAttribute("promoError", promoError);

        model.addAttribute("userInfo", user);
        model.addAttribute("canRedeem", canRedeem);
        model.addAttribute("loyaltyPoints", loyaltyPoints);

        return "home/confirm";
    }

    @PostMapping("/confirm/checkout")
    public String checkout(@RequestParam Integer showtimeId,
                           @RequestParam String seats,
                           @RequestParam BigDecimal totalPrice,
                           @RequestParam(name = "promoCode", required = false) String promoCode,
                           @RequestParam(name = "method", defaultValue = "SEPAY") PaymentMethod method,
                           @RequestParam(name = "redeemCount", required = false) Integer redeemCount,
                           @AuthenticationPrincipal CustomUserDetails currentUser,
                           RedirectAttributes redirectAttributes) {

        if (currentUser == null) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng đăng nhập trước khi thanh toán.");
            return "redirect:/login";
        }

        // Get user ID and validate
        Integer userId = currentUser.getId();
        if (userId == null) {
            redirectAttributes.addFlashAttribute("error", "Lỗi xác thực người dùng. Vui lòng đăng nhập lại.");
            return "redirect:/login";
        }

        // Reload user from database to ensure we have the latest data (especially for points)
        User user = userService.findById(userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin người dùng. Vui lòng đăng nhập lại."));
        
        // Ensure user has valid ID
        if (user.getId() == null) {
            redirectAttributes.addFlashAttribute("error", "Lỗi dữ liệu người dùng. Vui lòng đăng nhập lại.");
            return "redirect:/login";
        }

        List<String> seatCodes = List.of(seats.split(","))
                .stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        int seatCount = seatCodes.size();

        BigDecimal rawTotal = totalPrice != null ? totalPrice : BigDecimal.ZERO;
        BigDecimal payableTotal = rawTotal;
        boolean hasPromo = promoCode != null && !promoCode.isBlank();
        if (hasPromo) {
            // Sử dụng method checkCode với user context để kiểm tra ownership cho CLAIMED codes
            var promo = promotionCodeService.checkCode(promoCode.trim(), user);
            if (promo == null) {
                redirectAttributes.addFlashAttribute("error", "Mã khuyến mãi không hợp lệ hoặc đã được sử dụng.");
                redirectAttributes.addAttribute("showtimeId", showtimeId);
                redirectAttributes.addAttribute("seats", seats);
                redirectAttributes.addAttribute("totalPrice", rawTotal);
                return "redirect:/confirm";
            }
            double discounted = promotionCodeService.applyDiscount(promoCode.trim(), rawTotal.doubleValue());
            payableTotal = BigDecimal.valueOf(discounted).max(BigDecimal.ZERO);
        }

        if (hasPromo && method == PaymentMethod.POINT) {
            redirectAttributes.addFlashAttribute("error", "Đã áp mã khuyến mãi, không thể đổi điểm.");
            redirectAttributes.addAttribute("showtimeId", showtimeId);
            redirectAttributes.addAttribute("seats", seats);
            redirectAttributes.addAttribute("totalPrice", rawTotal);
            redirectAttributes.addAttribute("promoCode", promoCode);
            return "redirect:/confirm";
        }

        // Tính số điểm cần đổi (theo số vé muốn đổi, làm tròn xuống)
        BigDecimal pointsToRedeem = null;
        if (method == PaymentMethod.POINT) {
            int redeem = (redeemCount != null && redeemCount > 0) ? Math.min(redeemCount, seatCount) : seatCount;
            if (redeem > 0 && seatCount > 0) {
                pointsToRedeem = payableTotal
                        .multiply(BigDecimal.valueOf(redeem))
                        .divide(BigDecimal.valueOf(seatCount), 0, java.math.RoundingMode.DOWN);
            }
        }

        // Nếu là thanh toán SePay, redirect đến trang QR
        if (method == PaymentMethod.SEPAY) {
            // Tạo mã đơn hàng
            String orderId = "ORDER" + System.currentTimeMillis();
            
            // Lưu pending payment vào database
            // Ensure user is not null before creating PendingPayment
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "Lỗi xác thực người dùng. Vui lòng đăng nhập lại.");
                return "redirect:/login";
            }
            
            PendingPayment pendingPayment = PendingPayment.builder()
                    .orderId(orderId)
                    .showtimeId(showtimeId)
                    .seats(seats)
                    .totalPrice(payableTotal)
                    .promoCode(promoCode)
                    .user(user)
                    .paymentMethod(PaymentMethod.SEPAY)
                    .status("PENDING")
                    .promoFinalized(false)
                    .build();
            pendingPaymentRepository.save(pendingPayment);
            
            // Tạo QR code từ SePay
            SePayResponse qrResponse = sePayService.createPaymentQR(
                orderId,
                payableTotal.intValue(),
                "Thanh toan ve xem phim"
            );
            
            // Lưu thông tin vào session để hiển thị trang QR
            redirectAttributes.addFlashAttribute("qrCode", qrResponse.getData().getQr());
            redirectAttributes.addFlashAttribute("amount", payableTotal);
            redirectAttributes.addFlashAttribute("orderId", orderId);
            redirectAttributes.addFlashAttribute("showtimeId", showtimeId);
            redirectAttributes.addFlashAttribute("seats", seats);
            redirectAttributes.addFlashAttribute("totalPrice", rawTotal);
            redirectAttributes.addFlashAttribute("promoCode", promoCode);
            
            return "redirect:/payment/sepay";
        }

        bookingCheckoutService.checkoutAndSendEmail(showtimeId, seatCodes, payableTotal, method, user, pointsToRedeem);

        // Refresh authentication to update points in navbar
        refreshUserAuthentication(currentUser);

        redirectAttributes.addFlashAttribute("success", "Đặt vé thành công! Vui lòng kiểm tra email để nhận QR.");
        redirectAttributes.addAttribute("showtimeId", showtimeId);
        redirectAttributes.addAttribute("seats", seats);
        redirectAttributes.addAttribute("totalPrice", rawTotal);
        if (hasPromo) {
            redirectAttributes.addAttribute("promoCode", promoCode);
        }
        return "redirect:/confirm";
    }

    @GetMapping("home/profile")
    public String profile(@AuthenticationPrincipal CustomUserDetails currentUser,
                          Model model){
        User user = userService.findById(currentUser.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        model.addAttribute("user", user);
        return "home/profile";
    }

    @GetMapping("/payment/sepay")
    public String sePayQR(Model model) {
        return "home/sepay-payment";
    }

    @GetMapping("/payment/sepay/check")
    @ResponseBody
    public Map<String, Object> checkSePayPaymentStatus(@RequestParam String orderId) {
        Map<String, Object> response = new HashMap<>();
        
        PendingPayment payment = pendingPaymentRepository.findByOrderId(orderId).orElse(null);
        
        if (payment == null) {
            response.put("status", "NOT_FOUND");
            response.put("message", "Không tìm thấy đơn hàng");
            return response;
        }
        
        response.put("status", payment.getStatus());
        response.put("message", getStatusMessage(payment.getStatus()));
        return response;
    }
    
    private String getStatusMessage(String status) {
        return switch (status) {
            case "COMPLETED" -> "Thanh toán thành công!";
            case "PENDING" -> "Đang chờ thanh toán...";
            case "EXPIRED" -> "Đã hết hạn thanh toán";
            case "CANCELLED" -> "Đã hủy";
            default -> "Không xác định";
        };
    }

    /**
     * Refresh authentication principal to update user information in session
     * This ensures the navbar displays updated points after payment
     */
    private void refreshUserAuthentication(CustomUserDetails currentUser) {
        if (currentUser == null) {
            return;
        }
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails) {
                CustomUserDetails currentPrincipal = (CustomUserDetails) authentication.getPrincipal();
                // Only refresh if it's the same user
                if (currentPrincipal.getUsername().equals(currentUser.getUsername())) {
                    // Reload user from database to get latest data
                    User freshUser = userService.findById(currentUser.getId())
                            .orElse(null);
                    if (freshUser != null) {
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
            }
        } catch (Exception e) {
            // Log error but don't fail the request
            // Points are already saved in database, user can see updated points after reload
            System.err.println("Error refreshing authentication: " + e.getMessage());
        }
    }

    @GetMapping("/admin")
    public String admin(){
        return "admin/admin";
    }

    @GetMapping("home/staff/showtimes")
    public String staff(){
        return "staff/staff";
    }
}
