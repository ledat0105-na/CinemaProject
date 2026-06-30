// src/main/java/hunglcb/example/module5/service/StaffService.java
package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.ChangePasswordRequest;
import hunglcb.example.module5.dto.request.ProfileUpdateRequest;
import hunglcb.example.module5.dto.request.StaffRequestDTO;
import hunglcb.example.module5.dto.response.RoleResponseDTO;
import hunglcb.example.module5.dto.response.StaffResponseDTO;
import hunglcb.example.module5.entity.Staff;
import hunglcb.example.module5.entity.Role;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.StaffRepository;
import hunglcb.example.module5.repository.RoleRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ValidationException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class StaffService implements IStaffService {

    private final StaffRepository staffRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileUploadService fileUploadService;

    // TẠO MỚI NHÂN VIÊN
    @Override
    public StaffResponseDTO createStaff(StaffRequestDTO dto) {

        try {
            Role staffRole = roleRepository.findByName("ROLE_STAFF")
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy vai trò nhân viên"));

            Staff staff = Staff.builder()
                    .username(dto.getUsername())
                    .password(passwordEncoder.encode(dto.getPassword())) // BẮT BUỘC có password khi tạo mới
                    .fullName(dto.getFullName())
                    .email(dto.getEmail())
                    .phone(dto.getPhone())
                    .idCard(dto.getIdCard())
                    .address(dto.getAddress())
                    .birthDate(dto.getBirthDate())
                    .gender(dto.getGender())
                    .avatarUrl(dto.getAvatarUrl()) // LẤY ĐƯỜNG DẪN ẢNH ĐÃ XỬ LÝ TỪ CONTROLLER
                    .role(staffRole)
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .build();

            // Format: NV + 6-digit random number (length <= 8) to fit column length
            String tempCode = "NV" + String.format("%06d", ThreadLocalRandom.current().nextInt(0, 1_000_000));
            staff.setStaffCode(tempCode);

            // SAVE ONCE TO GET ID, THEN GENERATE staffCode BASED ON ID AND UPDATE
            Staff savedStaff = staffRepository.save(staff);

            String code = "NV" + String.format("%06d", savedStaff.getId());
            if (!code.equals(savedStaff.getStaffCode())) {
                savedStaff.setStaffCode(code);
                savedStaff = staffRepository.save(savedStaff);
            }

            return toResponseDTO(savedStaff);
        } catch (DataIntegrityViolationException e) {
            // BẮT LỖI TRÙNG TỪ DATABASE (Duplicate entry)
            String message = e.getMostSpecificCause().getMessage();

            if (message.contains("UKikcos5mg2rbdhyg1v5dbyu5is") || message.contains("email")) {
                throw new IllegalArgumentException("Email đã được sử dụng!");
            }
            if (message.contains("username")) {
                throw new IllegalArgumentException("Tên đăng nhập đã tồn tại!");
            }
            if (message.contains("phone")) {
                throw new IllegalArgumentException("Số điện thoại đã được sử dụng!");
            }
            if (message.contains("id_card")) {
                throw new IllegalArgumentException("Số CMND/CCCD đã tồn tại!");
            }

            throw new IllegalArgumentException("Dữ liệu bị trùng, vui lòng kiểm tra lại!");
        }
    }


    // ============================= UPDATE =============================
    @Override
    public StaffResponseDTO updateStaff(Integer id, StaffRequestDTO dto) {
        Staff staff = staffRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Nhân viên không tồn tại"));

        // Kiểm tra trùng – nếu có bất kỳ trường nào trùng thì ném lỗi chung
        validateUniqueFields(dto, id);

        // Cập nhật thông tin cơ bản
        staff.setFullName(dto.getFullName());
        staff.setEmail(dto.getEmail().trim());
        staff.setPhone(dto.getPhone().trim());
        staff.setIdCard(dto.getIdCard().trim());
        staff.setAddress(dto.getAddress());
        staff.setBirthDate(dto.getBirthDate());
        staff.setGender(dto.getGender());
        staff.setActive(dto.getActive());


        // Xử lý avatar
        if (dto.getAvatarUrl() != null && !dto.getAvatarUrl().equals(staff.getAvatarUrl())) {
            if (staff.getAvatarUrl() != null && !staff.getAvatarUrl().isBlank()) {
                fileUploadService.deleteOldAvatar(staff.getAvatarUrl());
            }
            staff.setAvatarUrl(dto.getAvatarUrl());
        }

        // Cập nhật mật khẩu nếu có nhập mới
        if (dto.getPassword() != null && !dto.getPassword().trim().isEmpty()) {
            staff.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        Staff updated = staffRepository.save(staff);
        return toResponseDTO(updated);
    }

    // ============================= VALIDATE TRÙNG =============================
    private void validateUniqueFields(StaffRequestDTO dto, Integer excludeId) {
        String username = dto.getUsername().trim();
        String email = dto.getEmail().trim();
        String phone = dto.getPhone().trim();
        String idCard = dto.getIdCard().trim();

        boolean hasDuplicate = false;
        StringBuilder errorMessage = new StringBuilder();

        // Kiểm tra username trùng
        if (excludeId == null ? staffRepository.existsByUsernameIgnoreCase(username)
                : staffRepository.existsByUsernameIgnoreCaseAndIdNot(username, excludeId)) {
            hasDuplicate = true;
        }

        // Kiểm tra email trùng
        if (excludeId == null ? staffRepository.existsByEmailIgnoreCase(email)
                : staffRepository.existsByEmailIgnoreCaseAndIdNot(email, excludeId)) {
            hasDuplicate = true;
        }

        // Kiểm tra số điện thoại trùng
        if (excludeId == null ? staffRepository.existsByPhone(phone)
                : staffRepository.existsByPhoneAndIdNot(phone, excludeId)) {
            hasDuplicate = true;
        }

        // Kiểm tra CMND/CCCD trùng
        if (excludeId == null ? staffRepository.existsByIdCard(idCard)
                : staffRepository.existsByIdCardAndIdNot(idCard, excludeId)) {
            hasDuplicate = true;
        }

        if (hasDuplicate) {
            throw new IllegalArgumentException("Dữ liệu bị trùng, vui lòng thử lại!");
        }
    }

    // CHUYỂN ENTITY → DTO – ĐÃ CÓ staffCode TỰ ĐỘNG
    private StaffResponseDTO toResponseDTO(Staff staff) {
        return StaffResponseDTO.builder()
                .id(staff.getId())
                .staffCode(staff.getStaffCode()) // Lấy từ DB – ĐÚNG
                .username(staff.getUsername())
                .fullName(staff.getFullName())
                .email(staff.getEmail())
                .phone(staff.getPhone())
                .idCard(staff.getIdCard())
                .address(staff.getAddress())
                .birthDate(staff.getBirthDate())
                .gender(staff.getGender())
                .avatarUrl(staff.getAvatarUrl()) // ĐÃ THÊM – BẮT BUỘC!
                .roleId(staff.getRole().getId())
                .roleName(staff.getRole().getName())
                .active(staff.getActive())
                .createdAt(staff.getCreatedAt())
                .build();
    }

    // toRequestDTO – ĐÃ BỔ SUNG avatarUrl
    @Override
    public StaffRequestDTO toRequestDTO(StaffResponseDTO resp) {
        return StaffRequestDTO.builder()
                .id(resp.getId())
                .username(resp.getUsername())
                .fullName(resp.getFullName())
                .email(resp.getEmail())
                .phone(resp.getPhone())
                .idCard(resp.getIdCard())
                .address(resp.getAddress())
                .birthDate(resp.getBirthDate())
                .gender(resp.getGender())
                .active(resp.getActive())
                .avatarUrl(resp.getAvatarUrl()) // ĐÃ THÊM – ĐỂ GIỮ ẢNH KHI SỬA
                .build();
    }

    @Override
    public Staff getCurrentStaff(Principal principal) {

        if (principal == null) {
            throw new RuntimeException("Chưa đăng nhập staff");
        }

        String username = principal.getName(); // 👈 username đăng nhập

        return staffRepository.findByUsername(username)
                .orElseThrow(() ->
                        new RuntimeException("Không tìm thấy staff: " + username)
                );
    }

    // CÁC METHOD KHÁC GIỮ NGUYÊN (đã hoàn hảo)
    @Override
    @Transactional(readOnly = true)
    public StaffResponseDTO getStaffById(Integer id) {
        return staffRepository.findById(id)
                .map(this::toResponseDTO)
                .orElseThrow(() -> new RuntimeException("Nhân viên không tồn tại"));
    }

    public Staff getByUsername(String username) {
        return staffRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy staff: " + username));
    }

    @Override
    public void deleteStaff(Integer id) {
        Staff staff = staffRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Nhân viên với ID " + id + " không tồn tại"));

        if (!staff.getActive()) {
            throw new IllegalStateException("Nhân viên đã bị vô hiệu hóa trước đó");
        }

        staff.setActive(false);
        staffRepository.save(staff);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<StaffResponseDTO> getStaffsPaged(String search, Integer roleId, int page, int size,
            String sortBy, String sortDir) {
        Sort sort = "desc".equalsIgnoreCase(sortDir)
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Staff> staffPage = staffRepository.findAllWithSearchAndFilter(search, roleId, pageable);

        return staffPage.map(this::toResponseDTO);
    }

    @Override
    public List<RoleResponseDTO> getAllRoles() {
        return roleRepository.findAll().stream()
                .map(role -> {
                    RoleResponseDTO dto = new RoleResponseDTO();
                    dto.setId(role.getId());
                    dto.setName(role.getName());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffResponseDTO> getAllStaffs() {
        return staffRepository.findAll().stream()
                .map(this::toResponseDTO)
                .toList();
    }


    @Transactional
    public void updateMyProfile(String username, ProfileUpdateRequest dto) {
        Staff staff = staffRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Nhân viên không tồn tại"));

        if (!staff.getEmail().equalsIgnoreCase(dto.getEmail())
                && staffRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email đã tồn tại");
        }

        staff.setFullName(dto.getFullName());
        staff.setEmail(dto.getEmail());
        staff.setPhone(dto.getPhone());
        staff.setAddress(dto.getAddress());
        staff.setBirthDate(dto.getDob());
        staff.setGender(dto.getGender());

        staffRepository.save(staff);
    }

    @Transactional
    public void updateAvatar(Integer staffId, String avatarUrl) {
        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new RuntimeException("Nhân viên không tồn tại"));
        staff.setAvatarUrl(avatarUrl);
        staffRepository.save(staff);
    }

    @Override
    public void changePassword(String username, ChangePasswordRequest request) {

        Staff staff = staffRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User không tồn tại"));

        // Kiểm tra mật khẩu hiện tại
        if (!passwordEncoder.matches(request.getCurrentPassword(), staff.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng");
        }

        // Kiểm tra mật khẩu mới & xác nhận
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới và xác nhận mật khẩu không khớp");
        }

        if (passwordEncoder.matches(request.getNewPassword(), staff.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới không được trùng mật khẩu hiện tại");
        }

        // Encode & lưu
        String encoded = passwordEncoder.encode(request.getNewPassword());
        staff.setPassword(encoded);

        staffRepository.save(staff);
    }

    public Page<StaffResponseDTO> getInactiveStaffs(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        Page<Staff> staffPage;
        if (search != null && !search.trim().isEmpty()) {
            String keyword = search.trim();
            staffPage = staffRepository.findByActiveFalseAndFullNameContainingIgnoreCaseOrActiveFalseAndEmailContainingIgnoreCaseOrActiveFalseAndIdCardContainingIgnoreCase(
                    keyword, keyword, keyword, pageable);
        } else {
            staffPage = staffRepository.findByActiveFalse(pageable);
        }

        // MANUAL MAP TRỰC TIẾP – NHANH, KHÔNG CẦN MAPPER
        return staffPage.map(staff -> StaffResponseDTO.builder()
                .id(staff.getId())
                .staffCode(staff.getStaffCode())
                .username(staff.getUsername())
                .fullName(staff.getFullName())
                .email(staff.getEmail())
                .phone(staff.getPhone())
                .idCard(staff.getIdCard())
                .address(staff.getAddress())
                .birthDate(staff.getBirthDate())
                .gender(staff.getGender())
                .avatarUrl(staff.getAvatarUrl())
                .roleId(staff.getRole() != null ? staff.getRole().getId() : null)
                .roleName(staff.getRole() != null ? staff.getRole().getName() : null)
                .active(staff.getActive())
                .createdAt(staff.getCreatedAt())
                .build());
    }

    // ĐẾM SỐ NHÂN VIÊN KHÔNG HOẠT ĐỘNG (dùng cho badge trên list chính)
    public long countInactiveStaffs() {
        return staffRepository.countByActiveFalse();
    }
}