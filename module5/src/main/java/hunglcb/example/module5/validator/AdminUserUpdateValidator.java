package hunglcb.example.module5.validator;


import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.validation.Validator;

@Component
@RequiredArgsConstructor
public class AdminUserUpdateValidator implements Validator {

    private final UserRepository userRepository;

    @Override
    public boolean supports(Class<?> clazz) {
        return User.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        User user = (User) target;

        // Họ và tên
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "fullName", "NotBlank", "Họ và tên không được để trống");
        if (user.getFullName() != null && (user.getFullName().length() < 2 || user.getFullName().length() > 100)) {
            errors.rejectValue("fullName", "Size", "Họ và tên phải từ 2 đến 100 ký tự");
        }

        // Email
        ValidationUtils.rejectIfEmptyOrWhitespace(errors, "email", "NotBlank", "Email không được để trống");
        if (user.getEmail() != null && !user.getEmail().matches("^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$")) {
            errors.rejectValue("email", "Email", "Email không đúng định dạng");
        }

        // Kiểm tra email trùng (trừ chính user đang edit)
        if (user.getEmail() != null) {
            User existing = userRepository.findByEmail(user.getEmail()).orElse(null);
            if (existing != null && !existing.getId().equals(user.getId())) {
                errors.rejectValue("email", "Duplicate", "Email đã được sử dụng bởi thành viên khác");
            }
        }

        // Số điện thoại
        if (user.getPhone() != null && !user.getPhone().isBlank()) {
            if (!user.getPhone().matches("^0[0-9]{9}$")) {
                errors.rejectValue("phone", "Pattern", "Số điện thoại phải bắt đầu bằng 0 và có đúng 10 số");
            }
        }

        // Ngày sinh
        if (user.getDob() != null && user.getDob().isAfter(java.time.LocalDate.now())) {
            errors.rejectValue("dob", "Past", "Ngày sinh phải là ngày trong quá khứ");
        }

        // Giới tính
        if (user.getGender() == null) {
            errors.rejectValue("gender", "NotNull", "Vui lòng chọn giới tính");
        }

        // Điểm tích lũy
        if (user.getLoyaltyPoints() != null && user.getLoyaltyPoints() < 0) {
            errors.rejectValue("loyaltyPoints", "Min", "Điểm tích lũy không được âm");
        }

        // Trạng thái active
        if (user.getActive() == null) {
            errors.rejectValue("active", "NotNull", "Vui lòng chọn trạng thái tài khoản");
        }
    }
}