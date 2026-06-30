package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.ChangePasswordRequest;
import hunglcb.example.module5.dto.request.ProfileUpdateRequest;
import hunglcb.example.module5.dto.request.UserRequest;
import hunglcb.example.module5.dto.request.UserUpdateRequest;
import hunglcb.example.module5.entity.Booking;
import hunglcb.example.module5.entity.Role;
import hunglcb.example.module5.entity.Staff;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.enums.AuthProvider;
import hunglcb.example.module5.enums.Gender;
import hunglcb.example.module5.repository.BookingRepository;
import hunglcb.example.module5.repository.RoleRepository;
import hunglcb.example.module5.repository.StaffRepository;
import hunglcb.example.module5.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

@Service
public class UserService implements IUserService{
    @Autowired
    UserRepository userRepository;
    @Autowired
    RoleRepository roleRepository;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    PendingUserService pendingUserService;
    @Autowired
    OtpService otpService;
    @Autowired
    BookingRepository bookingRepository;
    @Autowired
    StaffRepository staffRepository;
    @Autowired
    IStaffService staffService;

    @Override
    public User getUserByMembershipCode(String memberCode) {
        return userRepository.findByMembershipCode(memberCode)
                .orElse(null);
    }

    @Override
    public Optional<User> findByUserName(String username) {
        return userRepository.findByUsername(username);
    }

    @Override
    public Optional<User> findById(Integer id) {
        return userRepository.findById(id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }


    @Override
    public boolean saveUserFromRequest(UserRequest userRequest) {
        if (userRepository.existsByEmail(userRequest.getEmail())) {
            String encodedPassword = passwordEncoder.encode(userRequest.getPassword());
            User user = userRepository.findByEmail(userRequest.getEmail()).get();
            user.setUsername(userRequest.getUsername());
            user.setPassword(encodedPassword);
            user.setDob(userRequest.getBirthDate());
            user.setGender(userRequest.getGender());
            user.setPhone(userRequest.getPhone());
            user.setAddress(userRequest.getAddress());
            user.setAvatarUrl(userRequest.getAvatarUrl());
            userRepository.save(user);
            return true;
        }
        String encodedPassword = passwordEncoder.encode(userRequest.getPassword());
        User user = new User();
        user.setUsername(userRequest.getUsername());
        user.setPassword(encodedPassword);
        user.setFullName(userRequest.getFullName());
        user.setDob(userRequest.getBirthDate());
        user.setGender(userRequest.getGender());
        user.setPhone(userRequest.getPhone());
        user.setAddress(userRequest.getAddress());
        user.setEmail(userRequest.getEmail());
        user.setAvatarUrl(userRequest.getAvatarUrl());
        user.setAuthProvider(AuthProvider.LOCAL);
        user.setCreatedAt(LocalDateTime.now());
        user.setLoyaltyPoints(0);
        user.setActive(true);

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Role USER not found"));
        user.setRole(userRole);

        String membershipCode = generateUniqueMembershipCode(user.getPhone());
        user.setMembershipCode(membershipCode);
        userRepository.save(user);
        return true;
    }

    @Override
    public User getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy người dùng với username: " + username));
    }

    @Override
    public void updateAvatar(Integer userId, String avatarUrl) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User không tồn tại với ID: " + userId));

        user.setAvatarUrl(avatarUrl);
        userRepository.save(user);
    }


    private String generateUniqueMembershipCode(String phoneNumber) {
        if (phoneNumber != null && !phoneNumber.isBlank()) {
            String codeFromPhone = "CIN" + phoneNumber;
            if (!userRepository.existsByMembershipCode(codeFromPhone)) {
                return codeFromPhone;
            }
        }
        String code;
        do {
            code = "CIN" + generateRandomDigits(10);
        } while (userRepository.existsByMembershipCode(code));

        return code;
    }

    private String generateRandomDigits(int length) {
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < length; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    public void updateProfile(String username, UserUpdateRequest req) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setFullName(req.getFullName());
        user.setDob(req.getDob());
        user.setGender(req.getGender());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setAddress(req.getAddress());

        userRepository.save(user);
    }

    @Override
    public void requestRegisterOtp(UserRequest userRequest) {
        pendingUserService.save(userRequest);
        otpService.sendRegisterOtp(userRequest.getEmail());
    }

    @Override
    @Transactional
    public boolean verifyRegisterOtpAndCreateUser(String email, String otp) {
        otpService.verifyRegisterOtpOrThrow(email, otp);
        UserRequest userRequest = pendingUserService.getOrThrow(email);
        return saveUserFromRequest(userRequest);
    }


    @Override
    public void resendRegisterOtp(String email) {
        pendingUserService.getOrThrow(email);
        otpService.resendRegisterOtp(email);
    }

    public void updatePassword(String username, ChangePasswordRequest request) {

        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            changePassword(userOpt.get().getUsername(), request);
            return;
        }

        Optional<Staff> staffOpt = staffRepository.findByUsername(username);
        if (staffOpt.isPresent()) {
            staffService.changePassword(username, request);
            return;
        }

        throw new RuntimeException("Không tìm thấy user với username: " + username);
    }


    public void changePassword(String username, ChangePasswordRequest request) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User không tồn tại"));

        // Nếu là account GOOGLE thì không cho đổi mật khẩu local
        if (user.getAuthProvider() != null && user.getAuthProvider() != AuthProvider.LOCAL) {
            throw new IllegalStateException("Tài khoản đăng nhập bằng " + user.getAuthProvider() + " không được đổi mật khẩu tại đây");
        }

        // Kiểm tra mật khẩu hiện tại
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng");
        }

        // Kiểm tra mật khẩu mới & xác nhận
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới và xác nhận mật khẩu không khớp");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới không được trùng mật khẩu hiện tại");
        }

        // Encode & lưu
        String encoded = passwordEncoder.encode(request.getNewPassword());
        user.setPassword(encoded);

        userRepository.save(user);
    }

    public Integer getUserIdByMembershipCode(String membershipCode) {
        return userRepository
                .findByMembershipCode(membershipCode)
                .orElseThrow(() ->
                        new RuntimeException("Membership code không tồn tại"))
                .getId();
    }

    @Transactional
    public void updateMyProfile(String username, ProfileUpdateRequest dto) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User không tồn tại"));

        user.setFullName(dto.getFullName());
        user.setDob(dto.getDob());
        user.setGender(Gender.valueOf(dto.getGender()));
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setAddress(dto.getAddress());

        userRepository.save(user);
    }

    @Transactional
    public void updateMyProfileByEmail(String authEmail, ProfileUpdateRequest dto) {
        User user = userRepository.findByEmail(authEmail)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy user theo email: " + authEmail));

        if (dto.getEmail() != null && !dto.getEmail().equalsIgnoreCase(authEmail)) {
            throw new IllegalArgumentException("Tài khoản Google không thể đổi email");
        }

        user.setFullName(dto.getFullName());
        user.setDob(dto.getDob());
        user.setGender(Gender.valueOf(dto.getGender()));
        user.setEmail(authEmail);
        user.setPhone(dto.getPhone());
        user.setAddress(dto.getAddress());

        userRepository.save(user);
    }
    public Page<User> getUsers(String keyword, int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        if (keyword == null || keyword.trim().isEmpty()) {
            return userRepository.findAll(pageable);
        } else {
            return userRepository.searchUsers(keyword.trim(), pageable);
        }
    }
    public Page<Booking> getBookingsByUserId(Integer userId, int page, int size) {
        Sort sort = Sort.by("bookingDate").descending(); // Mới nhất trước
        Pageable pageable = PageRequest.of(page, size, sort);

        // Giả sử bạn có BookingRepository với method findByUserId
        // Nếu chưa có, mình note ở dưới cách thêm
        return bookingRepository.findByUserId(userId, pageable);
    }
    @Transactional
    public void updateUserByAdmin(Integer userId, User userForm) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thành viên với ID: " + userId));

        // Chỉ cập nhật các trường được phép (không đổi password, role, provider...)
        user.setFullName(userForm.getFullName());
        user.setEmail(userForm.getEmail());
        user.setPhone(userForm.getPhone());
        user.setDob(userForm.getDob());
        user.setGender(userForm.getGender());
        user.setAddress(userForm.getAddress());
        user.setActive(userForm.getActive()); // Cho phép bật/tắt tài khoản
        user.setLoyaltyPoints(userForm.getLoyaltyPoints()); // Cập nhật điểm tích lũy

        userRepository.save(user);
    }
    


}
