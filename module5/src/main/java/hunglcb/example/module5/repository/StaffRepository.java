// src/main/java/hunglcb/example/module5/repository/StaffRepository.java
package hunglcb.example.module5.repository;

import hunglcb.example.module5.dto.request.ChangePasswordRequest;
import hunglcb.example.module5.dto.request.StaffRequestDTO;
import hunglcb.example.module5.dto.response.StaffResponseDTO;
import hunglcb.example.module5.entity.Staff;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StaffRepository extends JpaRepository<Staff, Integer> {
    @EntityGraph(attributePaths = {"role"})
    Optional<Staff> findByUsername(String username);
    
    @EntityGraph(attributePaths = {"role"})
    Optional<Staff> findByEmail(String email);
    
    @EntityGraph(attributePaths = {"role"})
    Optional<Staff> findByUsernameOrEmail(String username, String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    boolean existsByUsernameAndIdNot(String username, Integer id);

    boolean existsByEmailAndIdNot(String email, Integer id);

    @Query("SELECT s FROM Staff s WHERE " +
            "(:search IS NULL OR " +
            "LOWER(s.username) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(s.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(s.email) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "s.idCard LIKE CONCAT('%', :search, '%') OR " +
            "s.phone LIKE CONCAT('%', :search, '%')) " +
            "AND (:roleId IS NULL OR s.role.id = :roleId) " +
            "AND s.active = true")
    Page<Staff> findAllWithSearchAndFilter(
            @Param("search") String search,
            @Param("roleId") Integer roleId,
            Pageable pageable);

    // ==================== THÊM MỚI CHO VALIDATE TRÙNG ====================
    // 1. Username
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Integer id);

    // 2. Email
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);

    // 3. Số điện thoại
    boolean existsByPhone(String phone);
    boolean existsByPhoneAndIdNot(String phone, Integer idNot);

    // 4. CMND/CCCD
    boolean existsByIdCard(String idCard);
    boolean existsByIdCardAndIdNot(String idCard, Integer idNot);

    Page<Staff> findByActiveFalse(Pageable pageable);

    // Tìm nhân viên không hoạt động + search
    Page<Staff> findByActiveFalseAndFullNameContainingIgnoreCaseOrActiveFalseAndEmailContainingIgnoreCaseOrActiveFalseAndIdCardContainingIgnoreCase(
            String fullName, String email1, String idCard, Pageable pageable);

    // Đếm số nhân viên không hoạt động (nếu cần hiển thị badge)
    long countByActiveFalse();
}