// src/main/java/hunglcb/example/module5/controller/StaffRestController.java
package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.request.StaffRequestDTO;
import hunglcb.example.module5.dto.response.StaffResponseDTO;
import hunglcb.example.module5.service.FileUploadService;
import hunglcb.example.module5.service.IStaffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/staffs")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class StaffRestController {

    private final IStaffService staffService;
    private final FileUploadService fileUploadService;

    // 1. LẤY DANH SÁCH PHÂN TRANG
    @GetMapping
    public ResponseEntity<Page<StaffResponseDTO>> getAllPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false, defaultValue = "") String search,
            @RequestParam(required = false) Integer roleId) {

        Page<StaffResponseDTO> result = staffService.getStaffsPaged(
                search.isEmpty() ? null : search.trim(),
                roleId,
                page,
                size,
                sortBy,
                sortDir);
        return ResponseEntity.ok(result);
    }

    // 2. LẤY CHI TIẾT
    @GetMapping("/{id}")
    public ResponseEntity<StaffResponseDTO> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(staffService.getStaffById(id));
    }

    // 3. TẠO MỚI + UPLOAD ẢNH
    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<?> create(
            @Valid @RequestPart("staff") StaffRequestDTO dto,
            BindingResult bindingResult,
            @RequestPart(value = "avatarFile", required = false) MultipartFile avatarFile) {

        if (bindingResult.hasErrors()) {
            Map<String, String> errors = new HashMap<>();
            bindingResult.getFieldErrors().forEach(error ->
                    errors.put(error.getField(), error.getDefaultMessage()));
            return ResponseEntity.badRequest().body(errors);
        }

        try {
            if (avatarFile != null && !avatarFile.isEmpty()) {
                if (avatarFile.getSize() > 5 * 1024 * 1024) {
                    return ResponseEntity.badRequest().body(Map.of("avatarFile", "Ảnh không quá 5MB"));
                }
                if (!avatarFile.getContentType().startsWith("image/")) {
                    return ResponseEntity.badRequest().body(Map.of("avatarFile", "File phải là ảnh"));
                }
                String avatarUrl = fileUploadService.uploadAvatar(avatarFile, dto.getUsername());
                dto.setAvatarUrl(avatarUrl);
            }

            StaffResponseDTO created = staffService.createStaff(dto);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .header("Location", "/api/staffs/" + created.getId())
                    .body(created);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Lỗi upload ảnh"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Lỗi hệ thống"));
        }
    }

    // 4. CẬP NHẬT + UPLOAD ẢNH
    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    public ResponseEntity<?> update(
            @PathVariable Integer id,
            @Valid @RequestPart("staff") StaffRequestDTO dto,
            BindingResult bindingResult,
            @RequestPart(value = "avatarFile", required = false) MultipartFile avatarFile) {

        dto.setId(id);

        if (bindingResult.hasErrors()) {
            Map<String, String> errors = new HashMap<>();
            bindingResult.getFieldErrors().forEach(error ->
                    errors.put(error.getField(), error.getDefaultMessage()));
            return ResponseEntity.badRequest().body(errors);
        }

        try {
            StaffResponseDTO oldStaff = staffService.getStaffById(id);

            if (avatarFile != null && !avatarFile.isEmpty()) {
                if (avatarFile.getSize() > 5 * 1024 * 1024) {
                    return ResponseEntity.badRequest().body(Map.of("avatarFile", "Ảnh không quá 5MB"));
                }
                if (!avatarFile.getContentType().startsWith("image/")) {
                    return ResponseEntity.badRequest().body(Map.of("avatarFile", "File phải là ảnh"));
                }
                if (oldStaff.getAvatarUrl() != null && !oldStaff.getAvatarUrl().isEmpty()) {
                    fileUploadService.deleteOldAvatar(oldStaff.getAvatarUrl());
                }
                String avatarUrl = fileUploadService.uploadAvatar(avatarFile, dto.getUsername());
                dto.setAvatarUrl(avatarUrl);
            } else {
                dto.setAvatarUrl(oldStaff.getAvatarUrl());
            }

            StaffResponseDTO updated = staffService.updateStaff(id, dto);
            return ResponseEntity.ok(updated);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Lỗi upload ảnh"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Lỗi hệ thống"));
        }
    }

    // 5. XÓA
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        staffService.deleteStaff(id);
        return ResponseEntity.noContent().build();
    }
}