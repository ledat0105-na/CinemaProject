package hunglcb.example.module5.validator;

import hunglcb.example.module5.dto.request.ProfileUpdateRequest;
import hunglcb.example.module5.dto.request.UserRequest;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

@Component
public class ProfileUpdateRequestValidator implements Validator {

    private final UserRepository userRepository;

    public ProfileUpdateRequestValidator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return ProfileUpdateRequest.class.isAssignableFrom(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        ProfileUpdateRequest req = (ProfileUpdateRequest) target;

        // ===== EMAIL UNIQUE =====
        if (req.getEmail() != null) {
            User existing = userRepository.findByEmail(req.getEmail()).orElse(null);

            // email tồn tại nhưng không phải của chính user
            if (existing != null && !existing.getId().equals(req.getId())) {
                errors.rejectValue("email", "email.exists", "Email đã được đăng ký");
            }
        }

        // ===== PHONE FORMAT =====
        if (req.getPhone() != null && !req.getPhone().isBlank()) {
            if (!req.getPhone().matches("^(0|\\+84)(3|5|7|8|9)[0-9]{8}$")) {
                errors.rejectValue("phone", "phone.invalid", "Số điện thoại không hợp lệ");
            }
        }
    }
}
