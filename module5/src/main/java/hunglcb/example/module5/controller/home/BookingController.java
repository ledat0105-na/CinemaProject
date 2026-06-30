package hunglcb.example.module5.controller.home;

import hunglcb.example.module5.dto.response.TicketHistoryResponse;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.security.CustomUserDetails;
import hunglcb.example.module5.service.IBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
public class BookingController {

    @Autowired
    IBookingService bookingService;

    @GetMapping("/account/bookings")
    public String bookings(Authentication authentication, Model model) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal() instanceof String) {
            return "redirect:/login";
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomUserDetails cud) {
            Integer userId = cud.getUser().getId();
            List<TicketHistoryResponse> ticketHistoryResponse =
                    bookingService.getTicketHistoryByUserID(userId);

            model.addAttribute("ticketHistory", ticketHistoryResponse);
            return "home/account/bookings";
        }

        return "redirect:/login";
    }

    @GetMapping("/account/search-ticket-history")
    @ResponseBody
    public List<TicketHistoryResponse> searchTicketHistory(
            @AuthenticationPrincipal CustomUserDetails cud,
            @RequestParam(name = "q", required = false, defaultValue = "") String q
    ) {
        if (cud == null) return List.of();

        Integer userId = cud.getUser().getId();
        String keyword = (q == null) ? "" : q.trim();

        if (keyword.isEmpty()) {
            return bookingService.getTicketHistoryByUserID(userId);
        }

        return bookingService.searchTicketHistoryByUserID(userId, keyword);
    }
}

