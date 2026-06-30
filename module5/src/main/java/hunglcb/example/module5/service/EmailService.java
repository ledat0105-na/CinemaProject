package hunglcb.example.module5.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendHtmlEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    "UTF-8"
            );

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            try {
                helper.setFrom("mung.hokha@gmail.com", "CinemaGo");
            } catch (UnsupportedEncodingException e) {
                helper.setFrom("mung.hokha@gmail.com");
            }

            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send HTML email", e);
        }
    }

    public void sendHtmlEmailWithInline(String to,
                                        String subject,
                                        String htmlContent,
                                        String contentId,
                                        byte[] inlineBytes,
                                        String contentType) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    true,
                    "UTF-8"
            );

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);
            helper.addInline(contentId, new org.springframework.core.io.ByteArrayResource(inlineBytes), contentType);

            try {
                helper.setFrom("mung.hokha@gmail.com", "CinemaGo");
            } catch (UnsupportedEncodingException e) {
                helper.setFrom("mung.hokha@gmail.com");
            }

            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send HTML email with inline", e);
        }
    }

    public void sendOtp(String to, String otp) {
        String subject = "Mã xác thực OTP - CinemaGo";
        String html = """
        <div style="font-family:Arial,sans-serif;line-height:1.6">
          <h2>CinemaGo - Xác thực email</h2>
          <p>Mã OTP của bạn là:</p>
          <div style="font-size:28px;font-weight:700;letter-spacing:6px;margin:16px 0">%s</div>
          <p>Mã có hiệu lực trong <b>5 phút</b>. Vui lòng không chia sẻ mã này cho bất kỳ ai.</p>
        </div>
        """.formatted(otp);

        sendHtmlEmail(to, subject, html);
    }

}


