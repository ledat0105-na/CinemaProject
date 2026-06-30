package hunglcb.example.module5.controller.admin;

import hunglcb.example.module5.entity.Staff;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.StaffRepository;
import hunglcb.example.module5.repository.UserRepository;
import hunglcb.example.module5.security.CustomStaffDetails;
import hunglcb.example.module5.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/admin/change-password")
public class ChangePasswordController {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StaffRepository staffRepository;

    @GetMapping
    public String showChangePasswordForm(Model model) {
        return "admin/change-password";
    }

    @PostMapping
    public String changePassword(
            @AuthenticationPrincipal Object principal,
            @RequestParam("currentPassword") String currentPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            RedirectAttributes redirectAttributes) {

        // Validate passwords match
        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("error", "Mật khẩu mới và xác nhận mật khẩu không khớp.");
            return "redirect:/admin/change-password";
        }

        // Validate password length
        if (newPassword.length() < 6) {
            redirectAttributes.addFlashAttribute("error", "Mật khẩu mới phải có ít nhất 6 ký tự.");
            return "redirect:/admin/change-password";
        }

        // Check current password and update
        boolean success = false;
        String errorMessage = null;

        if (principal instanceof CustomUserDetails) {
            // User account
            CustomUserDetails userDetails = (CustomUserDetails) principal;
            Optional<User> userOpt = userRepository.findById(userDetails.getId());
            
            if (userOpt.isPresent()) {
                User user = userOpt.get();
                if (passwordEncoder.matches(currentPassword, user.getPassword())) {
                    user.setPassword(passwordEncoder.encode(newPassword));
                    userRepository.save(user);
                    success = true;
                } else {
                    errorMessage = "Mật khẩu hiện tại không đúng.";
                }
            }
        } else if (principal instanceof CustomStaffDetails) {
            // Staff account
            CustomStaffDetails staffDetails = (CustomStaffDetails) principal;
            Optional<Staff> staffOpt = staffRepository.findById(staffDetails.getId());
            
            if (staffOpt.isPresent()) {
                Staff staff = staffOpt.get();
                if (passwordEncoder.matches(currentPassword, staff.getPassword())) {
                    staff.setPassword(passwordEncoder.encode(newPassword));
                    staffRepository.save(staff);
                    success = true;
                } else {
                    errorMessage = "Mật khẩu hiện tại không đúng.";
                }
            }
        }

        if (success) {
            redirectAttributes.addFlashAttribute("success", "Đổi mật khẩu thành công!");
            return "redirect:/admin/change-password";
        } else {
            redirectAttributes.addFlashAttribute("error", errorMessage != null ? errorMessage : "Có lỗi xảy ra khi đổi mật khẩu.");
            return "redirect:/admin/change-password";
        }
    }
}

