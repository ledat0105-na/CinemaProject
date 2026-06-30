package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.request.OtpVerifyRequest;
import hunglcb.example.module5.dto.request.ResetPasswordRequest;
import hunglcb.example.module5.dto.request.UserRequest;
import hunglcb.example.module5.service.IUserService;
import hunglcb.example.module5.service.PasswordResetService;
import hunglcb.example.module5.validator.UserRequestValidator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @Autowired
    PasswordResetService passwordResetService;
    @Autowired
    UserRequestValidator userRequestValidator;
    @Autowired
    IUserService userService;

    @GetMapping("/login")
    public String showLoginPage() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() &&
                !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
            return "redirect:/home";
        }
        return "auth/login";
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "auth/forgot_password";
    }

    @PostMapping("/forgot-password")
    public String handleForgotPassword(
            @RequestParam("email") String email,
            HttpServletRequest request,
            Model model) {

        String appUrl = request.getRequestURL()
                .toString()
                .replace(request.getRequestURI(), "");

        passwordResetService.processForgotPassword(email, appUrl);

        model.addAttribute("message",
                "Nếu email tồn tại trong hệ thống, link đặt lại mật khẩu đã được gửi tới email của bạn.");
        return "auth/forgot_password";
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam("token") String token, Model model) {

        if (!passwordResetService.isValidToken(token)) {
            model.addAttribute("error",
                    "Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.");
            return "auth/reset_password_error";
        }

        ResetPasswordRequest dto = new ResetPasswordRequest();
        dto.setToken(token);
        model.addAttribute("resetPassword", dto);

        return "auth/reset_password";
    }

    @PostMapping("/reset-password")
    public String handleResetPassword(
            @ModelAttribute("resetPassword") ResetPasswordRequest dto,
            Model model) {

        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            model.addAttribute("error", "Mật khẩu xác nhận không khớp.");
            return "auth/reset_password";
        }

        boolean success = passwordResetService.resetPassword(
                dto.getToken(), dto.getNewPassword()
        );

        if (!success) {
            model.addAttribute("error",
                    "Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.");
            return "auth/reset_password_error";
        }

        model.addAttribute("message",
                "Đặt lại mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới.");
        return "auth/login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() &&
                !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
            return "redirect:/home";
        }
        model.addAttribute("userRequest", new UserRequest());
        return "auth/register";
    }


    @PostMapping("/register")
    public String registerProcess(
            @Valid @ModelAttribute("userRequest") UserRequest userRequest,
            BindingResult bindingResult,
            Model model
    ) {
        userRequestValidator.validate(userRequest, bindingResult);

        if (bindingResult.hasErrors()) {
            model.addAttribute("error_message", "Thông tin không hợp lệ");
            return "auth/register";
        }

        try {
            userService.requestRegisterOtp(userRequest);
        } catch (Exception e) {
            model.addAttribute("error_message", e.getMessage());
            return "auth/register";
        }

        OtpVerifyRequest otpForm = new OtpVerifyRequest();
        otpForm.setEmail(userRequest.getEmail());

        model.addAttribute("otpForm", otpForm);
        model.addAttribute("message", "Mã OTP đã được gửi tới email. Vui lòng nhập OTP để hoàn tất đăng ký.");
        return "auth/verify_otp";
    }

    @PostMapping("/register/verify-otp")
    public String verifyOtp(
            @Valid @ModelAttribute("otpForm") OtpVerifyRequest otpForm,
            BindingResult bindingResult,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error_message", "Vui lòng nhập OTP hợp lệ");
            return "auth/verify_otp";
        }

        try {
            boolean ok = userService.verifyRegisterOtpAndCreateUser(
                    otpForm.getEmail(),
                    otpForm.getOtp()
            );

            if (!ok) {
                model.addAttribute("error_message", "Xác thực OTP thất bại");
                return "auth/verify_otp";
            }

            return "auth/register-success";

        } catch (Exception e) {
            model.addAttribute("error_message", e.getMessage());
            return "auth/verify_otp";
        }
    }

    @PostMapping("/register/resend-otp")
    public String resendOtp(@RequestParam("email") String email, Model model) {

        OtpVerifyRequest otpForm = new OtpVerifyRequest();
        otpForm.setEmail(email);
        model.addAttribute("otpForm", otpForm);

        try {
            userService.resendRegisterOtp(email);
            model.addAttribute("message", "Đã gửi lại OTP tới email của bạn.");
        } catch (Exception e) {
            model.addAttribute("error_message", e.getMessage());
        }

        return "auth/verify_otp";
    }

}
