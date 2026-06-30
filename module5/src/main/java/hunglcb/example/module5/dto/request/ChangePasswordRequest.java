package hunglcb.example.module5.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChangePasswordRequest {

    @NotBlank(message = "Mật khẩu hiện tại không được để trống")
    private String currentPassword;

    @NotBlank(message = "Không được để trống")
    @Size(min = 5, max = 50, message = "Số ký tự hợp lệ từ 5 đến 50")
    private String newPassword;

    @NotBlank(message = "Không được để trống")
    private String confirmNewPassword;
}
