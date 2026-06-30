// src/main/java/hunglcb/example/module5/controller/StaffController.java
package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.request.StaffRequestDTO;
import hunglcb.example.module5.dto.response.StaffResponseDTO;
import hunglcb.example.module5.entity.Staff;
import hunglcb.example.module5.service.FileUploadService;
import hunglcb.example.module5.service.IStaffService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/admin/staffs")
@RequiredArgsConstructor
public class StaffController {

    private final IStaffService staffService;
    private final FileUploadService fileUploadService;

    // ==================== DANH SÁCH NHÂN VIÊN – ĐẦY ĐỦ THAM SỐ ====================
    @GetMapping({"", "/"})
    public String listStaffs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false, defaultValue = "") String search,
            Model model) {

        Page<StaffResponseDTO> staffPage = staffService.getStaffsPaged(
                search.isEmpty() ? null : search.trim(),
                null,
                page,
                size,
                sortBy,
                sortDir);

        model.addAttribute("staffPage", staffPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", staffPage.getTotalPages());
        model.addAttribute("totalItems", staffPage.getTotalElements());
        model.addAttribute("search", search);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("reverseSortDir", "asc".equalsIgnoreCase(sortDir) ? "desc" : "asc");

        return "admin/staff/list";
    }

    // ==================== FORM THÊM MỚI – ĐẦY ĐỦ ====================
    @GetMapping("/create")
    public String showCreateForm(Model model) {
        if (!model.containsAttribute("staff")) {
            model.addAttribute("staff", new StaffRequestDTO());
        }
        model.addAttribute("isEdit", false);
        model.addAttribute("pageTitle", "Thêm nhân viên mới");
        return "admin/staff/add";
    }

    // ==================== FORM CHỈNH SỬA – ĐẦY ĐỦ ID ====================
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") Integer id, Model model, RedirectAttributes redirect) {
        try {
            StaffResponseDTO staffResp = staffService.getStaffById(id);
            StaffRequestDTO dto = staffService.toRequestDTO(staffResp);

            if (!model.containsAttribute("staff")) {
                model.addAttribute("staff", dto);
            }
            model.addAttribute("isEdit", true);
            model.addAttribute("pageTitle", "Chỉnh sửa nhân viên");
            return "admin/staff/edit";

        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Không tìm thấy nhân viên với ID: " + id);
            return "redirect:/admin/staffs";
        }
    }

    // ==================== THÊM MỚI – ĐẦY ĐỦ THAM SỐ ====================
    @PostMapping("/save")
    public String save(
            @Valid @ModelAttribute("staff") StaffRequestDTO dto,
            BindingResult result,
            @RequestParam("confirmPassword") String confirmPassword,
            @RequestParam(value = "avatarFile", required = false) MultipartFile avatarFile,
            RedirectAttributes redirect) {

        if (result.hasErrors()) {
            redirect.addFlashAttribute("org.springframework.validation.BindingResult.staff", result);
            redirect.addFlashAttribute("staff", dto);
            return "redirect:/admin/staffs/create";
        }

        // === FIX BUG: KIỂM TRA MẬT KHẨU KHỚP NHAU ===
        if (!dto.getPassword().equals(confirmPassword)) {
            redirect.addFlashAttribute("businessError", "Mật khẩu và nhập lại mật khẩu không khớp!");
            redirect.addFlashAttribute("staff", dto);
            return "redirect:/admin/staffs/create";
        }

        // Nếu muốn bắt buộc có mật khẩu khi thêm mới
        if (dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
            redirect.addFlashAttribute("businessError", "Vui lòng nhập mật khẩu cho nhân viên mới!");
            redirect.addFlashAttribute("staff", dto);
            return "redirect:/admin/staffs/create";
        }

        try {
            if (avatarFile != null && !avatarFile.isEmpty()) {
                if (avatarFile.getSize() > 10 * 1024 * 1024) { // 10MB
                    redirect.addFlashAttribute("businessError", "Ảnh đại diện không được vượt quá 10MB");
                    redirect.addFlashAttribute("staff", dto);
                    return "redirect:/admin/staffs/create";
                } else {
                    String avatarUrl = fileUploadService.uploadAvatar(avatarFile, dto.getUsername());
                    dto.setAvatarUrl(avatarUrl);
                }
            }

            staffService.createStaff(dto);
            redirect.addFlashAttribute("success", "Thêm nhân viên thành công!");
            return "redirect:/admin/staffs";

        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("businessError", e.getMessage());
            redirect.addFlashAttribute("staff", dto);
            return "redirect:/admin/staffs/create";

        } catch (Exception e) {
            redirect.addFlashAttribute("businessError", "Có lỗi xảy ra, vui lòng thử lại!");
            redirect.addFlashAttribute("staff", dto);
            return "redirect:/admin/staffs/create";
        }
    }

    // ==================== CẬP NHẬT – ĐẦY ĐỦ ID & THAM SỐ ====================
    @PostMapping("/update/{id}")
    public String update(
            @PathVariable("id") Integer id,
            @Valid @ModelAttribute("staff") StaffRequestDTO dto,
            BindingResult result,
            @RequestParam(value = "avatarFile", required = false) MultipartFile avatarFile,
            RedirectAttributes redirect) {

        dto.setId(id);

        if (result.hasErrors()) {
            redirect.addFlashAttribute("org.springframework.validation.BindingResult.staff", result);
            redirect.addFlashAttribute("staff", dto);
            return "redirect:/admin/staffs/edit/" + id;
        }

        try {
            StaffResponseDTO oldStaff = staffService.getStaffById(id);

            if (avatarFile != null && !avatarFile.isEmpty()) {
                if (oldStaff.getAvatarUrl() != null && !oldStaff.getAvatarUrl().isBlank()) {
                    fileUploadService.deleteOldAvatar(oldStaff.getAvatarUrl());
                }
                String newUrl = fileUploadService.uploadAvatar(avatarFile, dto.getUsername());
                dto.setAvatarUrl(newUrl);
            } else {
                dto.setAvatarUrl(oldStaff.getAvatarUrl());
            }

            staffService.updateStaff(id, dto);
            redirect.addFlashAttribute("success", "Cập nhật nhân viên thành công!");
            return "redirect:/admin/staffs";

        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("businessError", e.getMessage());
            redirect.addFlashAttribute("staff", dto);
            redirect.addFlashAttribute("org.springframework.validation.BindingResult.staff", result);
            return "redirect:/admin/staffs/edit/" + id;

        } catch (IOException e) {
            redirect.addFlashAttribute("businessError", "Lỗi upload ảnh: " + e.getMessage());
            redirect.addFlashAttribute("staff", dto);
            return "redirect:/admin/staffs/edit/" + id;

        } catch (Exception e) {
            redirect.addFlashAttribute("businessError", "Có lỗi xảy ra khi cập nhật!");
            redirect.addFlashAttribute("staff", dto);
            return "redirect:/admin/staffs/edit/" + id;
        }
    }

    // Trang xác nhận xóa (hiển thị thông tin read-only)
    @GetMapping("/delete/confirm/{id}")
    public String showDeleteConfirm(@PathVariable("id") Integer id, Model model, RedirectAttributes redirect) {
        try {
            StaffResponseDTO staffResp = staffService.getStaffById(id);
            StaffRequestDTO dto = staffService.toRequestDTO(staffResp);

            model.addAttribute("staff", dto);
            model.addAttribute("pageTitle", "Xác nhận xóa nhân viên");
            model.addAttribute("isDeleteConfirm", true); // dùng trong template nếu cần phân biệt
            return "admin/staff/delete-confirm";

        } catch (EntityNotFoundException e) {
            redirect.addFlashAttribute("error", "Không tìm thấy nhân viên với ID: " + id);
            return "redirect:/admin/staffs";
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Lỗi hệ thống khi tải thông tin nhân viên");
            return "redirect:/admin/staffs";
        }
    }

    // Thực hiện xóa (soft delete) – chỉ gọi từ modal confirm
    @PostMapping("/delete/{id}")
    public String delete(@PathVariable("id") Integer id, RedirectAttributes redirect) {
        try {
            staffService.deleteStaff(id);
            redirect.addFlashAttribute("success", "Xóa nhân viên thành công!");
        } catch (EntityNotFoundException e) {
            redirect.addFlashAttribute("error", "Không tìm thấy nhân viên để xóa");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage()); // "Nhân viên đã bị vô hiệu hóa trước đó"
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Không thể xóa nhân viên do lỗi hệ thống");
        }
        return "redirect:/admin/staffs";
    }

    @GetMapping("/inactive")
    public String inactiveList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            Model model) {

        Page<StaffResponseDTO> staffPage = staffService.getInactiveStaffs(page, size, search);

        model.addAttribute("staffPage", staffPage);
        model.addAttribute("search", search);
        model.addAttribute("inactiveCount", staffService.countInactiveStaffs()); // để hiển thị badge nếu cần

        return "admin/staff/inactive"; // → templates/admin/staff/inactive.html
    }
}