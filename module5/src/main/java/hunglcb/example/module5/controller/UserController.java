package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.request.ChangePasswordRequest;
import hunglcb.example.module5.dto.request.ProfileUpdateRequest;
import hunglcb.example.module5.dto.request.UserUpdateRequest;
import hunglcb.example.module5.entity.Staff;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.UserRepository;
import hunglcb.example.module5.security.CustomStaffDetails;
import hunglcb.example.module5.security.CustomUserDetails;
import hunglcb.example.module5.service.AvatarService;
import hunglcb.example.module5.service.StaffService;
import hunglcb.example.module5.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class UserController {
    @Autowired
    private AvatarService avatarService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private StaffService staffService;

    @PostMapping("/update-avatar")
    public ResponseEntity<?> updateAvatar(
            @RequestParam("avatar") MultipartFile file,
            Authentication authentication
    ) {
        try {
            Object principal = authentication.getPrincipal();

            // USER
            if (principal instanceof CustomUserDetails) {
                CustomUserDetails cud = (CustomUserDetails) principal;
                User user = userService.getByUsername(cud.getUsername());

                String avatarUrl = avatarService.store(file, "user", user.getId());
                userService.updateAvatar(user.getId(), avatarUrl);

                refreshAuthentication(authentication);
                return ResponseEntity.ok().build();
            }

            // STAFF
            if (principal instanceof CustomStaffDetails) {
                CustomStaffDetails csd = (CustomStaffDetails) principal;
                Staff staff = staffService.getByUsername(csd.getUsername());

                String avatarUrl = avatarService.store(file, "staff", staff.getId());
                staffService.updateAvatar(staff.getId(), avatarUrl);

                refreshAuthentication(authentication);
                return ResponseEntity.ok().build();
            }

            return ResponseEntity.status(401).body("Chưa đăng nhập");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Upload avatar thất bại");
        }
    }


    @GetMapping("/account/profile")
    public String profile(Authentication authentication, Model model) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getPrincipal() instanceof String) {
            return "redirect:/login";
        }

        Object principal = authentication.getPrincipal();

        // 1) USER login form
        if (principal instanceof CustomUserDetails cud) {
            User user = userService.getByUsername(cud.getUsername());
            model.addAttribute("user", user);
//            return "home/profile";
            return "home/account/profile";
        }

        // 2) STAFF login form
        if (principal instanceof CustomStaffDetails csd) {
            Staff staff = staffService.getByUsername(csd.getUsername());
            model.addAttribute("user", staff);
//            return "home/profile";
            return "home/account/profile";
        }

        // 3) OAuth2 Google
        if (principal instanceof org.springframework.security.oauth2.core.user.OAuth2User o2) {
            String email = o2.getAttribute("email");
            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy user theo email: " + email));
            model.addAttribute("user", user);
//            return "home/profile";
            return "home/account/profile";
        }

        return "redirect:/login";
    }


    @PostMapping("/update_profile")
    public ResponseEntity<?> updateProfile(
            @RequestBody @Valid ProfileUpdateRequest req,
            Authentication authentication
    ) {
        Object principal = authentication.getPrincipal();

        if (principal instanceof CustomStaffDetails csd) {
            staffService.updateMyProfile(csd.getUsername(), req);
            refreshAuthentication(authentication);
            return ResponseEntity.ok().build();
        }

        if (principal instanceof CustomUserDetails cud) {
            userService.updateMyProfile(cud.getUsername(), req);
            refreshAuthentication(authentication);
            return ResponseEntity.ok().build();
        }

        if (principal instanceof org.springframework.security.oauth2.core.user.OAuth2User o2) {
            String email = o2.getAttribute("email");
            userService.updateMyProfileByEmail(email, req);
            refreshAuthentication(authentication);
            return ResponseEntity.ok().build();
        }

        return ResponseEntity.status(401).body(Map.of("message", "Chưa đăng nhập"));
    }

    @GetMapping("/account/change-password")
    public String changePasswordPage() {
        return "home/account/change_password";
    }

//    @PostMapping("/change-password")
//    public ResponseEntity<?> changePassword(
//            @RequestBody @Valid ChangePasswordRequest request,
//            @AuthenticationPrincipal UserDetails principal
//    ) {
//        try {
//            userService.changePassword(principal.getUsername(), request);
//            return ResponseEntity.ok().build();
//        } catch (IllegalArgumentException e) {
//            return ResponseEntity.badRequest().body(e.getMessage());
//        } catch (IllegalStateException e) {
//            return ResponseEntity.status(403).body(e.getMessage());
//        } catch (Exception e) {
//            e.printStackTrace();
//            return ResponseEntity.internalServerError().body("Có lỗi xảy ra, vui lòng thử lại sau");
//        }
//    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @RequestBody @Valid ChangePasswordRequest request,
            BindingResult bindingResult,
            @AuthenticationPrincipal UserDetails principal
    ) {
        // 1) Bean Validation (@Valid) -> inline theo field
        if (bindingResult.hasErrors()) {
            Map<String, String> errors = new LinkedHashMap<>();
            for (FieldError fe : bindingResult.getFieldErrors()) {
                errors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
            }
            return ResponseEntity.badRequest().body(Map.of("errors", errors));
        }

        try {
            userService.updatePassword(principal.getUsername(), request);
            return ResponseEntity.ok(Map.of("message", "Đổi mật khẩu thành công"));
        } catch (IllegalArgumentException e) {
            // 2) Lỗi dữ liệu/logic -> 400 + map field
            Map<String, String> errors = new LinkedHashMap<>();

            String msg = e.getMessage() == null ? "" : e.getMessage().trim();

            if (msg.contains("Mật khẩu hiện tại")) {
                errors.put("currentPassword", msg);
            } else if (msg.contains("xác nhận") || msg.contains("không khớp")) {
                errors.put("confirmNewPassword", msg);
            } else if (msg.contains("không được trùng") || msg.contains("mật khẩu mới")) {
                errors.put("newPassword", msg);
            } else {
                errors.put("general", msg.isBlank() ? "Dữ liệu không hợp lệ" : msg);
            }

            return ResponseEntity.badRequest().body(Map.of("errors", errors));
        } catch (IllegalStateException e) {
            // 3) Case Google/no local password -> đổi sang 400 (theo yêu cầu)
            Map<String, String> errors = new LinkedHashMap<>();
            errors.put("general", e.getMessage() == null ? "Không thể đổi mật khẩu" : e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("errors", errors));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("errors", Map.of("general", "Có lỗi xảy ra, vui lòng thử lại sau")));
        }
    }

    private void refreshAuthentication(Authentication authentication) {
        Object principal = authentication.getPrincipal();

        // USER
        if (principal instanceof CustomUserDetails) {
            CustomUserDetails cud = (CustomUserDetails) principal;

            // load mới từ DB
            User freshUser = userService.getByUsername(cud.getUsername());

            // tạo principal mới (đúng constructor của bạn)
            CustomUserDetails newPrincipal = new CustomUserDetails(freshUser);

            UsernamePasswordAuthenticationToken newAuth =
                    new UsernamePasswordAuthenticationToken(
                            newPrincipal,
                            authentication.getCredentials(),
                            newPrincipal.getAuthorities()
                    );

            SecurityContextHolder.getContext().setAuthentication(newAuth);
            return;
        }

        // STAFF
        if (principal instanceof CustomStaffDetails) {
            CustomStaffDetails csd = (CustomStaffDetails) principal;

            Staff freshStaff = staffService.getByUsername(csd.getUsername());

            CustomStaffDetails newPrincipal = new CustomStaffDetails(freshStaff);

            UsernamePasswordAuthenticationToken newAuth =
                    new UsernamePasswordAuthenticationToken(
                            newPrincipal,
                            authentication.getCredentials(),
                            newPrincipal.getAuthorities()
                    );

            SecurityContextHolder.getContext().setAuthentication(newAuth);
        }
    }

}
