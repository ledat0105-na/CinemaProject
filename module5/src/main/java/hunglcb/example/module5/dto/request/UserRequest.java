package hunglcb.example.module5.dto.request;
import hunglcb.example.module5.enums.Gender;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRequest {
    @NotBlank(message = "Không được để trống")
    @Size(min = 5, max = 50, message = "Số ký tự hợp lệ từ 5 đến 50")
    private String username;

    @NotBlank(message = "Không được để trống")
    @Size(min = 5, max = 50, message = "Số ký tự hợp lệ từ 5 đến 50")
    private String password;

    @NotBlank(message = "Không được để trống")
    @Size(min = 5, max = 50, message = "Số ký tự hợp lệ từ 5 đến 50")
    private String confirmPassword;

    @NotBlank(message = "Không được để trống")
    @Size(min = 5, max = 100, message = "Số ký tự hợp lệ từ 5 đến 100")
    private String fullName;

    @Past(message = "Ngày sinh không hợp lệ")
    @NotNull(message = "Không được để trống")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthDate;

    @NotNull(message = "Không được để trống")
    @Column(columnDefinition = "ENUM('MALE', 'FEMALE', 'OTHER')")
    private Gender gender;

    @NotBlank(message = "Không được để trống")
    @Size(min = 5, max = 50, message = "Email không hợp lệ")
    private String email;

    @NotBlank(message = "Không được để trống")
    @Size(min = 9, max = 20, message = "Số điện thoại không hợp lệ")
    private String phone;

    private String address;

    private String avatarUrl;

    private boolean enabled = true;

}
