package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.PasswordResetToken;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.entity.Staff;
import hunglcb.example.module5.enums.AuthProvider;
import hunglcb.example.module5.repository.PasswordResetTokenRepository;
import hunglcb.example.module5.repository.UserRepository;
import hunglcb.example.module5.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final UserRepository userRepository;
    private final StaffRepository staffRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    // Token sống trong bao lâu (phút)
    private static final long EXPIRE_MINUTES = 15;


    public void processForgotPassword(String email, String appBaseUrl) {
        Optional<User> userOpt  = userRepository.findByEmail(email);
        Optional<Staff> staffOpt = staffRepository.findByEmail(email);

        // Không có trong cả 2 bảng -> thôi bỏ qua (hoặc có thể ném exception tuỳ ý)
        if (userOpt.isEmpty() && staffOpt.isEmpty()) {
            return;
        }

        // Nếu là User đăng nhập bằng Google thì không cho reset mật khẩu local
        if (userOpt.isPresent() && userOpt.get().getPassword() == null) {
            return;
        }

        String displayName;
        String targetEmail;

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            displayName = user.getFullName();
            targetEmail = user.getEmail();
        } else {
            // User không có nhưng Staff có
            Staff staff = staffOpt.get();
            displayName = staff.getFullName();
            targetEmail = staff.getEmail();
        }

        String token = UUID.randomUUID().toString();

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(token)
                .email(targetEmail)
                .expiryDate(LocalDateTime.now().plusMinutes(EXPIRE_MINUTES))
                .used(false)
                .build();

        tokenRepository.save(resetToken);

        String resetLink = appBaseUrl + "/reset-password?token=" + token;
        String subject = "Đặt lại mật khẩu";

        String content = """
                <html>
                  <body style="margin:0; padding:0; background:#f3f0f9; font-family:'Segoe UI', Arial, sans-serif;">
                    <table width="100%%" cellpadding="0" cellspacing="0" style="padding:30px 0;">
                      <tr>
                        <td align="center">
                          <table width="500" cellpadding="0" cellspacing="0"
                                 style="background:#ffffff; border-radius:14px; overflow:hidden; box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                
                            <!-- Header -->
                            <tr>
                              <td style="background:#a413ec; padding:25px 30px; text-align:center;">
                                <h1 style="color:#ffffff; margin:0; font-size:24px; font-weight:700;">
                                  CinemaGo – Đặt lại mật khẩu
                                </h1>
                              </td>
                            </tr>
                
                            <!-- Body -->
                            <tr>
                              <td style="padding:30px;">
                
                                <p style="font-size:16px; color:#333; margin-top:0;">
                                  Chào <b>%s</b>,
                                </p>
                
                                <p style="font-size:15px; color:#444; line-height:1.6;">
                                  Chúng tôi nhận được yêu cầu đặt lại mật khẩu cho tài khoản của bạn.
                                  Nhấn vào nút bên dưới để tạo mật khẩu mới:
                                </p>
                
                                <!-- Button -->
                                <div style="text-align:center; margin:30px 0;">
                                  <a href="%s"
                                     style="background:#a413ec; color:#ffffff; padding:14px 28px;
                                            font-size:15px; font-weight:600; text-decoration:none;
                                            border-radius:8px; display:inline-block;">
                                    Tạo mật khẩu mới
                                  </a>
                                </div>
                
                                <p style="font-size:13px; color:#666; line-height:1.5;">
                                  🔒 Liên kết có hiệu lực trong <b>%d phút</b>.
                                </p>
                
                                <p style="font-size:13px; color:#666; line-height:1.5;">
                                  Nếu bạn không yêu cầu thao tác này, vui lòng bỏ qua email.
                                </p>
                
                                <hr style="border:none; border-top:1px solid #eee; margin:25px 0;">
                
                                <!-- Footer -->
                                <p style="font-size:12px; color:#999; text-align:center; margin:0;">
                                  © 2025 CinemaGo. All rights reserved.
                                </p>
                              </td>
                            </tr>
                
                          </table>
                        </td>
                      </tr>
                    </table>
                  </body>
                </html>
                """.formatted(displayName, resetLink, EXPIRE_MINUTES);

        try {
            emailService.sendHtmlEmail(targetEmail, subject, content);
            System.out.println(">>> Email reset password đã được gửi tới: " + targetEmail);
        } catch (Exception e) {
            System.out.println(">>> LỖI KHI GỬI EMAIL: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Check token hợp lệ (cho GET /reset-password)
     */
    public boolean isValidToken(String token) {
        Optional<PasswordResetToken> tokenOpt = tokenRepository.findByToken(token);
        if (tokenOpt.isEmpty()) return false;

        PasswordResetToken resetToken = tokenOpt.get();

        if (resetToken.isUsed()) return false;
        if (resetToken.getExpiryDate().isBefore(LocalDateTime.now())) return false;

        return true;
    }

    /**
     * Đặt mật khẩu mới
     */
    public boolean resetPassword(String token, String newPassword) {
        Optional<PasswordResetToken> tokenOpt = tokenRepository.findByToken(token);
        if (tokenOpt.isEmpty()) return false;

        PasswordResetToken resetToken = tokenOpt.get();

        if (resetToken.isUsed() || resetToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            return false;
        }

        String email = resetToken.getEmail();

        // Thử update User trước
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setPassword(passwordEncoder.encode(newPassword));
            userRepository.save(user);
        } else {
            // Không có User -> thử tìm Staff
            Optional<Staff> staffOpt = staffRepository.findByEmail(email);
            if (staffOpt.isEmpty()) {
                return false; // token trỏ tới email không tồn tại trong hệ thống
            }
            Staff staff = staffOpt.get();
            staff.setPassword(passwordEncoder.encode(newPassword));
            staffRepository.save(staff);
        }

        resetToken.setUsed(true);
        tokenRepository.save(resetToken);

        return true;
    }
}
