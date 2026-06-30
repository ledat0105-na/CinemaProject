package hunglcb.example.module5.controller.admin;


import hunglcb.example.module5.entity.Booking;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.UserRepository;
import hunglcb.example.module5.service.UserService;
import hunglcb.example.module5.validator.AdminUserUpdateValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/staff")
@RequiredArgsConstructor
public class StaffUserController {

    private final UserService userService;

    @Autowired
    private UserRepository userRepository;
    @Autowired
    AdminUserUpdateValidator adminUserUpdateValidator;

    @GetMapping({"/user-list"})
    public String listUsers(
            @RequestParam(name = "keyword", required = false, defaultValue = "") String keyword,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            Model model) {

        Page<User> userPage = userService.getUsers(keyword.trim().isEmpty() ? null : keyword.trim(), page, size, sortBy, sortDir);

        model.addAttribute("users", userPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());
        model.addAttribute("totalItems", userPage.getTotalElements());
        model.addAttribute("keyword", keyword);
        model.addAttribute("size", size);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);

        return "admin/staff/user-list";
    }
    // Thêm vào class StaffUserController.java

    @GetMapping("/users/detail/{id}")
    public String userDetail(
            @PathVariable Integer id,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            Model model) {

        // Lấy thông tin user
        User user = userService.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thành viên với ID: " + id));

        // Lấy danh sách booking của user (phân trang)
        Page<Booking> bookingPage = userService.getBookingsByUserId(id, page, size);

        model.addAttribute("user", user);
        model.addAttribute("bookings", bookingPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", bookingPage.getTotalPages());
        model.addAttribute("totalBookings", bookingPage.getTotalElements());

        return "admin/staff/user-detail"; // → templates/admin/staff/user-detail.html
    }
    // Hiển thị form chỉnh sửa
    @GetMapping("/users/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model) {

        User user = userService.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thành viên với ID: " + id));


        model.addAttribute("user", user);
        return "admin/staff/user-edit";
    }

    // Xử lý dữ liệu gửi lên từ form
    @PostMapping("/users/edit/{id}")
    public String updateUser(
            @PathVariable Integer id,
            @ModelAttribute("user") User userForm,
            BindingResult bindingResult, // vẫn cần để hiển thị lỗi
            RedirectAttributes redirectAttributes,
            Model model) {

        // Lấy user hiện tại từ DB để so sánh (cần cho validate email trùng)
        User existingUser = userService.findById(id).orElseThrow();
        userForm.setId(id); // đảm bảo ID đúng

        // Dùng validator riêng
        adminUserUpdateValidator.validate(userForm, bindingResult);

        if (bindingResult.hasErrors()) {
            model.addAttribute("user", userForm);
            return "admin/staff/user-edit";
        }

        try {
            userService.updateUserByAdmin(id, userForm);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thành viên thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("businessError", "Cập nhật thất bại: " + e.getMessage());
        }

        return "redirect:/admin/staff/users/detail/" + id;
    }
}
