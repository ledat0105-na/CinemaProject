package hunglcb.example.module5.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OtpVerifyRequest {

    @Email
    @NotBlank
    private String email;

    @NotBlank
    private String otp;
}
