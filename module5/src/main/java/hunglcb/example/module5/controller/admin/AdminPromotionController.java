package hunglcb.example.module5.controller.admin;

import hunglcb.example.module5.dto.request.PromotionCampaignRequestDTO;
import hunglcb.example.module5.dto.response.PromotionListDTO;
import hunglcb.example.module5.service.FileUploadService;
import hunglcb.example.module5.service.IPromotionCampaignService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
@RequestMapping("/admin/promotions")
@RequiredArgsConstructor
public class AdminPromotionController {

    private final IPromotionCampaignService promotionCampaignService;
    private final FileUploadService fileUploadService;

    @GetMapping({ "", "/" })
    public String listPromotions(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "5") int size,
            @RequestParam(name = "sortBy", defaultValue = "id") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir,
            @RequestParam(name = "search", required = false, defaultValue = "") String search,
            @RequestParam(name = "status", required = false) String status,
            Model model) {

        List<PromotionListDTO> allPromotions;
        
        if (search != null && !search.trim().isEmpty()) {
            Page<PromotionListDTO> searchPage = promotionCampaignService.getPromotionCampaignsPaged(
                    search.trim(),
                    0,
                    Integer.MAX_VALUE,
                    sortBy,
                    sortDir);
            allPromotions = new java.util.ArrayList<>(searchPage.getContent());
        } else {
            allPromotions = new java.util.ArrayList<>(promotionCampaignService.getAllPromotionCampaigns());
        }

        if (status != null && !status.trim().isEmpty()) {
            final String statusFilter = status.trim();
            allPromotions = allPromotions.stream()
                    .filter(p -> p.getCampaignStatus() != null && statusFilter.equals(p.getCampaignStatus()))
                    .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));
        }

        java.util.Comparator<PromotionListDTO> comparator = getComparator(sortBy, sortDir);
        allPromotions.sort(comparator);

        int totalElements = allPromotions.size();
        int totalPages = (int) Math.ceil((double) totalElements / size);
        int start = page * size;
        int end = Math.min(start + size, totalElements);
        
        List<PromotionListDTO> pageContent = (start < totalElements) 
                ? allPromotions.subList(start, end) 
                : java.util.Collections.emptyList();

        Page<PromotionListDTO> promotionPage = new org.springframework.data.domain.PageImpl<>(
                pageContent,
                org.springframework.data.domain.PageRequest.of(page, size),
                totalElements);

        model.addAttribute("promotionPage", promotionPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalItems", totalElements);
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDir", sortDir);
        model.addAttribute("reverseSortDir", "asc".equalsIgnoreCase(sortDir) ? "desc" : "asc");
        model.addAttribute("pageTitle", "Quản lý khuyến mãi");

        return "admin/promotion/list";
    }

    private java.util.Comparator<PromotionListDTO> getComparator(String sortBy, String sortDir) {
        java.util.Comparator<PromotionListDTO> comparator;
        
        switch (sortBy.toLowerCase()) {
            case "name":
                comparator = java.util.Comparator.comparing(PromotionListDTO::getName, 
                        java.util.Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
                break;
            case "startdate":
                comparator = java.util.Comparator.comparing(
                        PromotionListDTO::getStartDate, 
                        java.util.Comparator.nullsLast(java.time.LocalDateTime::compareTo));
                break;
            case "enddate":
                comparator = java.util.Comparator.comparing(
                        PromotionListDTO::getEndDate, 
                        java.util.Comparator.nullsLast(java.time.LocalDateTime::compareTo));
                break;
            default:
                comparator = java.util.Comparator.comparing(
                        PromotionListDTO::getId, 
                        java.util.Comparator.nullsLast(Integer::compareTo));
        }
        
        return "desc".equalsIgnoreCase(sortDir) ? comparator.reversed() : comparator;
    }

    @GetMapping("/detail/{id}")
    public String showDetail(
            @PathVariable("id") Integer id,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) String status,
            Model model,
            RedirectAttributes redirect) {
        try {
            PromotionListDTO promotion = promotionCampaignService.getPromotionCampaignById(id);
            model.addAttribute("promotion", promotion);
            model.addAttribute("pageTitle", "Chi tiết đợt khuyến mãi");
            // Giữ lại các tham số để quay lại đúng trang với bộ lọc
            model.addAttribute("currentPage", page != null ? page : 0);
            model.addAttribute("currentSearch", search != null ? search : "");
            model.addAttribute("currentStatus", status != null ? status : "");
            return "admin/promotion/detail";
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Không tìm thấy đợt khuyến mãi với ID: " + id);
            return "redirect:/admin/promotions";
        }
    }

    @GetMapping("/create")
    public String showCreateForm(Model model, jakarta.servlet.http.HttpServletResponse response) {
        try {
            response.setContentType("text/html;charset=UTF-8");
            response.setCharacterEncoding("UTF-8");

            if (!model.containsAttribute("promotion")) {
                model.addAttribute("promotion", new PromotionCampaignRequestDTO());
            }
            model.addAttribute("isEdit", false);
            model.addAttribute("pageTitle", "Thêm đợt khuyến mãi");
            return "admin/promotion/add";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/admin/promotions";
        }
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(
            @PathVariable("id") Integer id,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) String status,
            Model model,
            RedirectAttributes redirect,
            jakarta.servlet.http.HttpServletResponse response) {

        try {
            response.setContentType("text/html;charset=UTF-8");
            response.setCharacterEncoding("UTF-8");

            PromotionListDTO promotionResp = promotionCampaignService.getPromotionCampaignById(id);

            if (!model.containsAttribute("promotion")) {
                model.addAttribute("promotion", promotionCampaignService.toRequestDTO(promotionResp));
            }

            model.addAttribute("isEdit", true);
            model.addAttribute("pageTitle", "Chỉnh sửa đợt khuyến mãi");
            // Lưu lại các tham số để redirect về đúng trang (đảm bảo không null)
            model.addAttribute("currentPage", page != null ? page : 0);
            model.addAttribute("currentSearch", search != null ? search : "");
            model.addAttribute("currentStatus", status != null ? status : "");

            return "admin/promotion/edit";

        } catch (Exception e) {
            e.printStackTrace();
            redirect.addFlashAttribute("error", "Không tìm thấy đợt khuyến mãi với ID: " + id);
            return "redirect:/admin/promotions";
        }
    }

    @PostMapping("/save")
    public String save(
            @ModelAttribute("promotion") PromotionCampaignRequestDTO dto,
            BindingResult result,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
            @RequestParam(name = "startDay", required = false) Integer startDay,
            @RequestParam(name = "startMonth", required = false) Integer startMonth,
            @RequestParam(name = "startYear", required = false) Integer startYear,
            @RequestParam(name = "startHour", required = false) Integer startHour,
            @RequestParam(name = "startMinute", required = false) Integer startMinute,
            @RequestParam(name = "endDay", required = false) Integer endDay,
            @RequestParam(name = "endMonth", required = false) Integer endMonth,
            @RequestParam(name = "endYear", required = false) Integer endYear,
            @RequestParam(name = "endHour", required = false) Integer endHour,
            @RequestParam(name = "endMinute", required = false) Integer endMinute,
            @RequestParam(name = "discountType", required = false) String discountType,
            Model model,
            RedirectAttributes redirect) {

        // Build LocalDateTime from day/month/year dropdowns
        if (startDay != null && startMonth != null && startYear != null && startHour != null && startMinute != null) {
            try {
                dto.setStartDate(LocalDateTime.of(startYear, startMonth, startDay, startHour, startMinute, 0));
            } catch (Exception e) {
                result.rejectValue("startDate", "error.startDate", "Thời gian bắt đầu không hợp lệ");
            }
        }
        if (endDay != null && endMonth != null && endYear != null && endHour != null && endMinute != null) {
            try {
                dto.setEndDate(LocalDateTime.of(endYear, endMonth, endDay, endHour, endMinute, 0));
            } catch (Exception e) {
                result.rejectValue("endDate", "error.endDate", "Thời gian kết thúc không hợp lệ");
            }
        }

        // Normalize discount fields based on discountType
        if (discountType != null) {
            if ("percent".equalsIgnoreCase(discountType)) {
                dto.setDiscountAmount(null);
            } else if ("amount".equalsIgnoreCase(discountType)) {
                dto.setDiscountPercentage(null);
            }
        }

        // Validate DTO
        if (dto.getId() == null) {
            // Thêm mới - validate
            if (dto.getName() == null || dto.getName().trim().isEmpty()) {
                result.rejectValue("name", "error.name", "Tiêu đề không được để trống");
            }
            if (dto.getStartDate() == null) {
                result.rejectValue("startDate", "error.startDate", "Thời gian bắt đầu không được để trống");
            }
            if (dto.getEndDate() == null) {
                result.rejectValue("endDate", "error.endDate", "Thời gian kết thúc không được để trống");
            }
            if (dto.getStartDate() != null && dto.getEndDate() != null
                    && !dto.getEndDate().isAfter(dto.getStartDate())) {
                result.rejectValue("endDate", "error.endDate", "Thời gian kết thúc phải sau thời gian bắt đầu");
            }
            if (dto.getDiscountPercentage() == null && (dto.getDiscountAmount() == null
                    || dto.getDiscountAmount().compareTo(java.math.BigDecimal.ZERO) <= 0)) {
                result.rejectValue("discountPercentage", "error.discount",
                        "Phải có mức giảm giá (phần trăm hoặc số tiền)");
            }
        }

        if (result.hasErrors()) {
            model.addAttribute("promotion", dto);
            model.addAttribute("isEdit", false);
            model.addAttribute("pageTitle", "Thêm đợt khuyến mãi");
            return "admin/promotion/add";
        }

        try {
            System.out.println("=== SAVE PROMOTION ===");
            System.out.println("ImageFile is null: " + (imageFile == null));
            if (imageFile != null) {
                System.out.println("ImageFile isEmpty: " + imageFile.isEmpty());
                System.out.println("ImageFile name: " + imageFile.getOriginalFilename());
                System.out.println("ImageFile size: " + imageFile.getSize());
            }

            if (imageFile != null && !imageFile.isEmpty()) {
                try {
                    String imageUrl = fileUploadService.uploadPromotionImage(imageFile, dto.getName());
                    System.out.println("Uploaded image URL: " + imageUrl);
                    dto.setImageUrl(imageUrl);
                } catch (Exception e) {
                    e.printStackTrace();
                    model.addAttribute("error", "Lỗi upload ảnh: " + e.getMessage());
                    model.addAttribute("promotion", dto);
                    model.addAttribute("isEdit", false);
                    model.addAttribute("pageTitle", "Thêm đợt khuyến mãi");
                    return "admin/promotion/add";
                }
            } else {
                System.out.println("No image file provided");
            }

            promotionCampaignService.createPromotionCampaign(dto);
            
            redirect.addFlashAttribute("success", "Thêm đợt khuyến mãi thành công!");
            return "redirect:/admin/promotions";

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Lỗi: " + e.getMessage());
            model.addAttribute("promotion", dto);
            model.addAttribute("isEdit", false);
            model.addAttribute("pageTitle", "Thêm đợt khuyến mãi");
            return "admin/promotion/add";
        }
    }

    @PostMapping("/update/{id}")
    public String update(
            @PathVariable("id") Integer id,
            @ModelAttribute("promotion") PromotionCampaignRequestDTO dto,
            BindingResult result,
            @RequestParam(name = "imageFile", required = false) MultipartFile imageFile,
            @RequestParam(name = "startDate", required = false) String startDateStr,
            @RequestParam(name = "endDate", required = false) String endDateStr,
            @RequestParam(name = "startDay", required = false) Integer startDay,
            @RequestParam(name = "startMonth", required = false) Integer startMonth,
            @RequestParam(name = "startYear", required = false) Integer startYear,
            @RequestParam(name = "startHour", required = false) Integer startHour,
            @RequestParam(name = "startMinute", required = false) Integer startMinute,
            @RequestParam(name = "endDay", required = false) Integer endDay,
            @RequestParam(name = "endMonth", required = false) Integer endMonth,
            @RequestParam(name = "endYear", required = false) Integer endYear,
            @RequestParam(name = "endHour", required = false) Integer endHour,
            @RequestParam(name = "endMinute", required = false) Integer endMinute,
            @RequestParam(name = "discountType", required = false) String discountType,
            @RequestParam(name = "discountAmountHidden", required = false) String discountAmountHidden,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "status", required = false) String status,
            Model model,
            RedirectAttributes redirect) {

        dto.setId(id);

        // Build LocalDateTime from datetime-local input (priority) or dropdowns (fallback)
        if (startDateStr != null && !startDateStr.trim().isEmpty()) {
            try {
                // Parse format: "yyyy-MM-dd HH:mm"
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
                dto.setStartDate(LocalDateTime.parse(startDateStr, formatter));
            } catch (Exception e) {
                result.rejectValue("startDate", "error.startDate", "Thời gian bắt đầu không hợp lệ");
            }
        } else if (startDay != null && startMonth != null && startYear != null && startHour != null && startMinute != null) {
            try {
                dto.setStartDate(LocalDateTime.of(startYear, startMonth, startDay, startHour, startMinute, 0));
            } catch (Exception e) {
                result.rejectValue("startDate", "error.startDate", "Thời gian bắt đầu không hợp lệ");
            }
        }
        
        if (endDateStr != null && !endDateStr.trim().isEmpty()) {
            try {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
                dto.setEndDate(LocalDateTime.parse(endDateStr, formatter));
            } catch (Exception e) {
                result.rejectValue("endDate", "error.endDate", "Thời gian kết thúc không hợp lệ");
            }
        } else if (endDay != null && endMonth != null && endYear != null && endHour != null && endMinute != null) {
            try {
                dto.setEndDate(LocalDateTime.of(endYear, endMonth, endDay, endHour, endMinute, 0));
            } catch (Exception e) {
                result.rejectValue("endDate", "error.endDate", "Thời gian kết thúc không hợp lệ");
            }
        }
        
        // Handle discountAmount - get from hidden field if available
        if (discountAmountHidden != null && !discountAmountHidden.trim().isEmpty()) {
            try {
                // Remove commas and parse
                String cleanAmount = discountAmountHidden.replace(",", "").trim();
                if (!cleanAmount.isEmpty()) {
                    dto.setDiscountAmount(new java.math.BigDecimal(cleanAmount));
                }
            } catch (Exception e) {
                result.rejectValue("discountAmount", "error.discountAmount", "Số tiền giảm giá không hợp lệ");
            }
        }

        if (discountType != null) {
            if ("percent".equalsIgnoreCase(discountType)) {
                dto.setDiscountAmount(null);
            } else if ("amount".equalsIgnoreCase(discountType)) {
                dto.setDiscountPercentage(null);
            }
        }

        // Validate
        if (dto.getName() == null || dto.getName().trim().isEmpty()) {
            result.rejectValue("name", "error.name", "Tiêu đề không được để trống");
        }
        if (dto.getStartDate() == null) {
            result.rejectValue("startDate", "error.startDate", "Thời gian bắt đầu không được để trống");
        }
        if (dto.getEndDate() == null) {
            result.rejectValue("endDate", "error.endDate", "Thời gian kết thúc không được để trống");
        }
        if (dto.getStartDate() != null && dto.getEndDate() != null && !dto.getEndDate().isAfter(dto.getStartDate())) {
            result.rejectValue("endDate", "error.endDate", "Thời gian kết thúc phải sau thời gian bắt đầu");
        }
        if (dto.getDiscountPercentage() == null && (dto.getDiscountAmount() == null
                || dto.getDiscountAmount().compareTo(java.math.BigDecimal.ZERO) <= 0)) {
            result.rejectValue("discountPercentage", "error.discount", "Phải có mức giảm giá (phần trăm hoặc số tiền)");
        }

        if (result.hasErrors()) {
            model.addAttribute("promotion", dto);
            model.addAttribute("isEdit", true);
            model.addAttribute("pageTitle", "Chỉnh sửa đợt khuyến mãi");
            model.addAttribute("currentPage", page);
            model.addAttribute("currentSearch", search);
            model.addAttribute("currentStatus", status);
            return "admin/promotion/edit";
        }

        try {
            PromotionListDTO oldPromotion = promotionCampaignService.getPromotionCampaignById(id);

            if (imageFile != null && !imageFile.isEmpty()) {
                if (oldPromotion.getImageUrl() != null && !oldPromotion.getImageUrl().isEmpty()) {
                    fileUploadService.deleteOldPromotionImage(oldPromotion.getImageUrl());
                }
                String imageUrl = fileUploadService.uploadPromotionImage(imageFile, dto.getName());
                dto.setImageUrl(imageUrl);
            } else {
                dto.setImageUrl(oldPromotion.getImageUrl());
            }

            promotionCampaignService.updatePromotionCampaign(id, dto);
            redirect.addFlashAttribute("success", "Cập nhật đợt khuyến mãi thành công!");
            
            // Xây dựng URL redirect với các tham số page, search, status
            // Đảm bảo page không null
            int pageNum = (page != null) ? page : 0;
            StringBuilder redirectUrl = new StringBuilder("/admin/promotions?page=").append(pageNum);
            
            if (search != null && !search.trim().isEmpty()) {
                try {
                    redirectUrl.append("&search=").append(URLEncoder.encode(search.trim(), StandardCharsets.UTF_8));
                } catch (Exception e) {
                    // Nếu encode lỗi, vẫn thêm search nhưng không encode
                    redirectUrl.append("&search=").append(search.trim());
                }
            }
            if (status != null && !status.trim().isEmpty()) {
                try {
                    redirectUrl.append("&status=").append(URLEncoder.encode(status.trim(), StandardCharsets.UTF_8));
                } catch (Exception e) {
                    // Nếu encode lỗi, vẫn thêm status nhưng không encode
                    redirectUrl.append("&status=").append(status.trim());
                }
            }
            return "redirect:" + redirectUrl.toString();

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Lỗi: " + e.getMessage());
            model.addAttribute("promotion", dto);
            model.addAttribute("isEdit", true);
            model.addAttribute("currentPage", page);
            model.addAttribute("currentSearch", search);
            model.addAttribute("currentStatus", status);
            return "admin/promotion/edit";
        }
    }

    @PostMapping("/delete/{id}")
    public String delete(
            @PathVariable("id") Integer id,
            RedirectAttributes redirect) {

        try {
            PromotionListDTO promotion = promotionCampaignService.getPromotionCampaignById(id);
            if (promotion.getImageUrl() != null && !promotion.getImageUrl().isEmpty()) {
                fileUploadService.deleteOldPromotionImage(promotion.getImageUrl());
            }

            promotionCampaignService.deletePromotionCampaign(id);
            redirect.addFlashAttribute("success", "Xóa đợt khuyến mãi thành công!");
        } catch (Exception e) {
            e.printStackTrace();
            redirect.addFlashAttribute("error", "Không thể xóa đợt khuyến mãi: " + e.getMessage());
        }
        return "redirect:/admin/promotions";
    }
}
