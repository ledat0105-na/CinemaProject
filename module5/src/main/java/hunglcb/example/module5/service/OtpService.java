package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.EmailOtp;
import hunglcb.example.module5.repository.EmailOtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OtpService {
    private final EmailOtpRepository emailOtpRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    private static final Duration TTL = Duration.ofMinutes(5);
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    @Transactional
    public void resendRegisterOtp(String email) {
        sendOtp(email, "REGISTER", true);
    }

    @Transactional
    public void sendRegisterOtp(String email) {
        sendOtp(email, "REGISTER", false);
    }
//    @Transactional
//    public void sendRegisterOtp(String email) {
//        String otp = randomOtp6();
//
//        EmailOtp e = emailOtpRepository.findTopByEmailAndPurposeOrderByIdDesc(email, "REGISTER")
//                .orElse(EmailOtp.builder().email(email).purpose("REGISTER").build());
//
//        e.setOtpHash(passwordEncoder.encode(otp));
//        e.setExpiryDate(LocalDateTime.now().plus(TTL));
//        e.setAttempts(0);
//        e.setUsed(false);
//
//        emailOtpRepository.save(e);
//        emailService.sendOtp(email, otp);
//    }

    private void sendOtp(String email, String purpose, boolean isResend) {
        EmailOtp e = emailOtpRepository.findTopByEmailAndPurposeOrderByIdDesc(email, purpose)
                .orElse(EmailOtp.builder().email(email).purpose(purpose).build());

        // Chặn spam resend
        if (isResend && e.getLastSentAt() != null) {
            LocalDateTime nextAllowed = e.getLastSentAt().plus(RESEND_COOLDOWN);
            if (nextAllowed.isAfter(LocalDateTime.now())) {
                long secondsLeft = Duration.between(LocalDateTime.now(), nextAllowed).getSeconds();
                throw new IllegalStateException("Vui lòng thử lại sau " + secondsLeft + " giây.");
            }
        }

        String otp = randomOtp6();

        e.setOtpHash(passwordEncoder.encode(otp));
        e.setExpiryDate(LocalDateTime.now().plus(TTL));
        e.setAttempts(0);
        e.setUsed(false);
        e.setLastSentAt(LocalDateTime.now());

        emailOtpRepository.save(e);

        // Gửi email bằng service bạn đang có
        emailService.sendOtp(email, otp);
    }

    @Transactional
    public void verifyRegisterOtpOrThrow(String email, String otp) {
        EmailOtp e = emailOtpRepository.findTopByEmailAndPurposeOrderByIdDesc(email, "REGISTER")
                .orElseThrow(() -> new IllegalArgumentException("OTP không hợp lệ"));

        if (e.isUsed()) throw new IllegalStateException("OTP đã sử dụng trước đó");
        if (e.getExpiryDate().isBefore(LocalDateTime.now())) throw new IllegalArgumentException("Mã OTP đã hết hạn");
        if (e.getAttempts() >= MAX_ATTEMPTS) throw new IllegalArgumentException("Bạn đã thử quá nhiều lần");

        e.setAttempts(e.getAttempts() + 1);

        if (!passwordEncoder.matches(otp, e.getOtpHash())) {
            emailOtpRepository.save(e);
            throw new IllegalArgumentException("OTP không hợp lệ");
        }

        e.setUsed(true);
        emailOtpRepository.save(e);
    }

    private String randomOtp6() {
        int n = ThreadLocalRandom.current().nextInt(100000, 1000000);
        return String.valueOf(n);
    }
}

