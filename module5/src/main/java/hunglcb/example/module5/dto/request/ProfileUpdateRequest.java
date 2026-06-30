package hunglcb.example.module5.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class ProfileUpdateRequest {
    private Long id;

    @NotBlank(message = "Không được để trống")
    @Size(min = 5, max = 100, message = "Số ký tự hợp lệ từ 5 đến 100")
    private String fullName;

    @NotNull(message = "Không được để trống")
    @Past(message = "Ngày sinh phải nhỏ hơn ngày hiện tại")
    private LocalDate dob;

    @NotBlank(message = "Không được để trống")
    private String gender; // "MALE" | "FEMALE" | "OTHER"

    @NotBlank(message = "Không được để trống")
    @Email(message = "Email không hợp lệ")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @NotBlank(message = "Không được để trống")
    @Size(min = 9, max = 20, message = "Số điện thoại không hợp lệ")
    @Pattern(
            regexp = "^(0|\\+84)(3|5|7|8|9)[0-9]{8}$",
            message = "Số điện thoại không hợp lệ"
    )
    private String phone;

    private String address;
}
