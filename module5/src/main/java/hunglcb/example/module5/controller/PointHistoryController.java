package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.response.PointHistoryPageResponse;
import hunglcb.example.module5.enums.PointTransactionType;
import hunglcb.example.module5.service.PointHistoryService;
import hunglcb.example.module5.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
@RequestMapping("/account")
public class PointHistoryController {

    private final PointHistoryService pointHistoryService;
    private final UserService userService;

    @GetMapping("/points")
    public String pointHistoryPage(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(name = "type", required = false) PointTransactionType type,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "15") int size,
            Model model
    ) {
        var user = userService.getByUsername(principal.getUsername());

        PointHistoryPageResponse result = pointHistoryService.getPointHistoryPage(
                user.getId(), type, from, to, page, size
        );

        model.addAttribute("currentPoints", result.getCurrentPoints());
        model.addAttribute("pointHistories", result.getHistories().getContent());
        model.addAttribute("pageData", result.getHistories());

        model.addAttribute("type", type);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("size", size);

        return "home/account/points";
    }
}
