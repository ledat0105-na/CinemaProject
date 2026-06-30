package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.ChangePasswordRequest;
import hunglcb.example.module5.dto.request.UserUpdateRequest;
import hunglcb.example.module5.entity.User;

import hunglcb.example.module5.dto.request.UserRequest;

import java.util.Optional;

public interface IUserService {
    User getUserByMembershipCode(String memberCode);
    Optional<User> findByUserName(String username);
    Optional<User> findById(Integer id);
    Optional<User> findByEmail(String email);
    boolean saveUserFromRequest(UserRequest user);
    User getByUsername(String username);
    void updateAvatar(Integer userId, String avatarUrl);
    void updateProfile(String username, UserUpdateRequest req);
    void requestRegisterOtp(UserRequest userRequest);
    boolean verifyRegisterOtpAndCreateUser(String email, String otp);
    void resendRegisterOtp(String email);
    void updatePassword(String username, ChangePasswordRequest request);
}
