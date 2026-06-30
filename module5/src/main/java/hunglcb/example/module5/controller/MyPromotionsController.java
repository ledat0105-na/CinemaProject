package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.response.MyPromotionCodeDTO;
import hunglcb.example.module5.entity.PromotionCode;
import hunglcb.example.module5.repository.PromotionCodeRepository;
import hunglcb.example.module5.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
public class MyPromotionsController {
    
    @Autowired
    private PromotionCodeRepository promotionCodeRepository;
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    
    private Optional<Integer> getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails) {
            CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
            return Optional.of(userDetails.getUser().getId());
        }
        return Optional.empty();
    }
    
    @GetMapping("/my-promotions")
    public String myPromotions(Model model, 
                               @RequestParam(required = false, defaultValue = "all") String filter,
                               @RequestParam(required = false, defaultValue = "0") int page) {
        Optional<Integer> userIdOpt = getCurrentUserId();
        
        if (userIdOpt.isEmpty()) {
            return "redirect:/login?redirect=/my-promotions";
        }
        
        try {
            Integer userId = userIdOpt.get();
            List<PromotionCode> userCodes = promotionCodeRepository.findByUserIdOrderByUsedAtDesc(userId);
            
            LocalDateTime now = LocalDateTime.now();
            
            for (PromotionCode pc : userCodes) {
                if (pc.getUsedAt() == null && pc.getUsedByUser() != null) {
                    pc.setUsedAt(now);
                    promotionCodeRepository.save(pc);
                }
            }
            
            userCodes = promotionCodeRepository.findByUserIdOrderByUsedAtDesc(userId);
            
            List<MyPromotionCodeDTO> allCodes = userCodes.stream()
                    .map(pc -> mapToDTO(pc, now))
                    .collect(Collectors.toList());
            
            List<MyPromotionCodeDTO> filteredCodes;
            switch (filter) {
                case "unused":
                    filteredCodes = allCodes.stream()
                            .filter(c -> !c.getIsUsed() && !c.getIsExpired())
                            .collect(Collectors.toList());
                    model.addAttribute("filter", "unused");
                    model.addAttribute("filterText", "Chưa sử dụng");
                    break;
                case "used":
                    filteredCodes = allCodes.stream()
                            .filter(c -> c.getIsUsed())
                            .collect(Collectors.toList());
                    model.addAttribute("filter", "used");
                    model.addAttribute("filterText", "Đã sử dụng");
                    break;
                case "expired":
                    filteredCodes = allCodes.stream()
                            .filter(c -> c.getIsExpired())
                            .collect(Collectors.toList());
                    model.addAttribute("filter", "expired");
                    model.addAttribute("filterText", "Đã hết hạn");
                    break;
                case "expiring":
                    filteredCodes = allCodes.stream()
                            .filter(c -> c.getIsExpiringSoon() && !c.getIsUsed() && !c.getIsExpired())
                            .collect(Collectors.toList());
                    model.addAttribute("filter", "expiring");
                    model.addAttribute("filterText", "Sắp hết hạn");
                    break;
                default:
                    filteredCodes = allCodes;
                    model.addAttribute("filter", "all");
                    model.addAttribute("filterText", "Tất cả");
                    break;
            }
            
            int pageSize = 6;
            int totalItems = filteredCodes.size();
            int totalPages = (int) Math.ceil((double) totalItems / pageSize);
            
            if (page < 0) page = 0;
            if (page >= totalPages && totalPages > 0) page = totalPages - 1;
            
            int start = page * pageSize;
            int end = Math.min(start + pageSize, totalItems);
            
            List<MyPromotionCodeDTO> pagedCodes = filteredCodes.subList(start, end);
            
            long totalCodes = allCodes.size();
            long availableCodes = allCodes.stream().filter(c -> !c.getIsUsed() && !c.getIsExpired()).count();
            long usedCodes = allCodes.stream().filter(c -> c.getIsUsed()).count();
            long expiredCodes = allCodes.stream().filter(c -> c.getIsExpired()).count();
            long expiringCodes = allCodes.stream().filter(c -> c.getIsExpiringSoon() && !c.getIsUsed() && !c.getIsExpired()).count();
            
            model.addAttribute("codes", pagedCodes);
            model.addAttribute("totalCodes", totalCodes);
            model.addAttribute("availableCodes", availableCodes);
            model.addAttribute("usedCodes", usedCodes);
            model.addAttribute("expiredCodes", expiredCodes);
            model.addAttribute("expiringCodes", expiringCodes);
            
            model.addAttribute("currentPage", page);
            model.addAttribute("totalPages", totalPages);
            model.addAttribute("totalItems", totalItems);
            model.addAttribute("pageSize", pageSize);
            
            List<Integer> pageNumbers = new java.util.ArrayList<>();
            int startPage = Math.max(0, page - 2);
            int endPage = Math.min(totalPages - 1, page + 2);
            for (int i = startPage; i <= endPage; i++) {
                pageNumbers.add(i);
            }
            model.addAttribute("pageNumbers", pageNumbers);
            
        } catch (Exception e) {
            model.addAttribute("error", "Không thể tải danh sách mã khuyến mãi");
            e.printStackTrace();
        }
        
        return "promotion/my-promotions";
    }
    
    private MyPromotionCodeDTO mapToDTO(PromotionCode pc, LocalDateTime now) {
        boolean isUsed = pc.getStatus().name().equals("USED");
        LocalDateTime endDate = pc.getCampaign().getEndDate();
        boolean isExpired = endDate != null && endDate.isBefore(now);
        
        boolean isExpiringSoon = false;
        if (endDate != null && !isExpired && !isUsed) {
            long daysUntilExpiry = java.time.temporal.ChronoUnit.DAYS.between(now, endDate);
            isExpiringSoon = daysUntilExpiry <= 3 && daysUntilExpiry >= 0;
        }
        
        String statusText;
        if (isExpired && !isUsed) {
            statusText = "Đã hết hạn";
        } else if (isUsed) {
            statusText = "Đã sử dụng";
        } else if (isExpiringSoon) {
            statusText = "Sắp hết hạn";
        } else {
            statusText = "Chưa sử dụng";
        }
        
        return MyPromotionCodeDTO.builder()
                .id(pc.getId())
                .codeValue(pc.getCodeValue())
                .campaignName(pc.getCampaign().getName())
                .discountDisplay(formatDiscount(
                        pc.getCampaign().getDiscountPercentage(),
                        pc.getCampaign().getDiscountAmount()))
                .claimedAt(pc.getUsedAt() != null ? pc.getUsedAt().format(DATE_FORMATTER) : "Chưa xác định")
                .isUsed(isUsed)
                .statusText(statusText)
                .endDate(endDate)
                .isExpired(isExpired)
                .isExpiringSoon(isExpiringSoon)
                .build();
    }
    
    private String formatDiscount(Integer discountPercentage, java.math.BigDecimal discountAmount) {
        if (discountPercentage != null && discountPercentage > 0) {
            return discountPercentage + "%";
        }
        if (discountAmount != null && discountAmount.compareTo(java.math.BigDecimal.ZERO) > 0) {
            return String.format("%,.0f", discountAmount.doubleValue()) + "đ";
        }
        return "Khuyến mãi";
    }
}

