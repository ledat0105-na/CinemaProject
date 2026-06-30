// src/main/java/hunglcb/example/module5/service/IStaffService.java
package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.ChangePasswordRequest;
import hunglcb.example.module5.dto.request.StaffRequestDTO;
import hunglcb.example.module5.dto.response.RoleResponseDTO;
import hunglcb.example.module5.dto.response.StaffResponseDTO;
import hunglcb.example.module5.entity.Staff;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.security.Principal;
import java.util.List;

public interface IStaffService {

    // CHỈ NHẬN DTO – ĐÃ CÓ SẴN avatarUrl
    StaffResponseDTO createStaff(StaffRequestDTO dto);

    StaffResponseDTO updateStaff(Integer id, StaffRequestDTO dto);

    StaffResponseDTO getStaffById(Integer id);

    Staff getByUsername(String username);

    void deleteStaff(Integer id);

    Page<StaffResponseDTO> getStaffsPaged(String search, Integer roleId, int page, int size,
            String sortBy, String sortDir);

    List<StaffResponseDTO> getAllStaffs();

    List<RoleResponseDTO> getAllRoles();

    // Dùng để chuyển từ Response → Request khi edit
    StaffRequestDTO toRequestDTO(StaffResponseDTO responseDTO);
    void changePassword(String username, ChangePasswordRequest request);

    Staff getCurrentStaff(Principal principal);
    Page<StaffResponseDTO> getInactiveStaffs(int page, int size, String search);

    long countInactiveStaffs();
}