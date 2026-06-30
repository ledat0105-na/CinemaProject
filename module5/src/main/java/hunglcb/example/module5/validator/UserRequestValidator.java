package hunglcb.example.module5.validator;

import hunglcb.example.module5.dto.request.UserRequest;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

@Component
public class UserRequestValidator implements Validator {

    @Autowired
    UserRepository userRepository;

    public UserRequestValidator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public boolean supports(Class<?> clazz) {
        return UserRequest.class.equals(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        UserRequest user = (UserRequest) target;
        if (userRepository.existsByUsername(user.getUsername())) {
            errors.rejectValue("username", "username.exists", "Tên tài khoản không hợp lệ");
        }

        if (userRepository.existsByEmail(user.getEmail())) {
            User userByEmail = userRepository.findByEmail(user.getEmail()).orElse(null);
            if (userByEmail != null && !userByEmail.getPassword().equals("")) {
                errors.rejectValue("email", "email.exists", "Email đã được đăng ký");
            }
        }

        if (!user.getPassword().equals(user.getConfirmPassword())) {
            errors.rejectValue("confirmPassword", "password.mismatch", "Mật khẩu nhập lại không khớp");
        }

        if(!user.getPhone().matches("^(0|\\+84)(3|5|7|8|9)[0-9]{8}$")) {
            errors.rejectValue("phone", "phone.invalid", "Số điện thoại không hợp lệ");
        }
    }
}
