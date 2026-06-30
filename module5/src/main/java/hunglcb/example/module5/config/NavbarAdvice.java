package hunglcb.example.module5.config;

import hunglcb.example.module5.security.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class NavbarAdvice {

    @ModelAttribute("navPoint")
    public int navPoint(Authentication auth) {

        if (auth == null || !auth.isAuthenticated()) {
            return 0;
        }

        Object principal = auth.getPrincipal();

        if (principal instanceof CustomUserDetails user) {
            return user.getUser().getLoyaltyPoints() == null
                    ? 0
                    : user.getUser().getLoyaltyPoints();
        }

        return 0;
    }

    @ModelAttribute("navIsUser")
    public boolean navIsUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_USER") || a.getAuthority().equals("USER"));
    }
}

