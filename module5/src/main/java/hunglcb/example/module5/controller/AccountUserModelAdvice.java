package hunglcb.example.module5.controller;

import hunglcb.example.module5.security.CustomStaffDetails;
import hunglcb.example.module5.security.CustomUserDetails;
import hunglcb.example.module5.service.StaffService;
import hunglcb.example.module5.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class AccountUserModelAdvice {

    private final UserService userService;
    private final StaffService staffService;

    public AccountUserModelAdvice(UserService userService, StaffService staffService) {
        this.userService = userService;
        this.staffService = staffService;
    }

    @ModelAttribute
    public void addCurrentUser(Authentication authentication, Model model,
                               jakarta.servlet.http.HttpServletRequest request) {

        String uri = request.getRequestURI();
        if (uri == null || !uri.startsWith("/account")) return; // chỉ account

        if (authentication == null || !authentication.isAuthenticated()) return;
        Object principal = authentication.getPrincipal();
        if (principal == null || principal instanceof String) return;

        if (principal instanceof CustomUserDetails cud) {
            model.addAttribute("user", userService.getByUsername(cud.getUsername()));
        } else if (principal instanceof CustomStaffDetails csd) {
            model.addAttribute("user", staffService.getByUsername(csd.getUsername()));
        } else if (principal instanceof org.springframework.security.oauth2.core.user.OAuth2User o2) {
            String email = o2.getAttribute("email");
            userService.findByEmail(email).ifPresent(u -> model.addAttribute("user", u));
        }
    }
}

