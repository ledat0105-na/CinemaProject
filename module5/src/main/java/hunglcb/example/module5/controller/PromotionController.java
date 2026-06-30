package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.response.PromotionDetailDTO;
import hunglcb.example.module5.dto.response.PromotionListDTO;
import hunglcb.example.module5.entity.PromotionCode;
import hunglcb.example.module5.repository.PromotionCodeRepository;
import hunglcb.example.module5.security.CustomUserDetails;
import hunglcb.example.module5.service.PromotionClaimService;
import hunglcb.example.module5.service.PromotionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
public class PromotionController {
    
    @Autowired
    private PromotionService promotionService;
    
    @Autowired
    private PromotionClaimService promotionClaimService;
    
    @Autowired
    private PromotionCodeRepository promotionCodeRepository;
    
    private Optional<Integer> getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails) {
            CustomUserDetails userDetails = (CustomUserDetails) auth.getPrincipal();
            return Optional.of(userDetails.getUser().getId());
        }
        return Optional.empty();
    }
    
    @GetMapping("/promotions")
    public String promotionsList(Model model, 
                                @RequestParam(required = false, defaultValue = "active") String filter) {
        List<PromotionListDTO> promotions;
        if ("upcoming".equals(filter)) {
            promotions = promotionService.getUpcomingPromotions();
            model.addAttribute("filter", "upcoming");
            model.addAttribute("filterText", "Sắp diễn ra");
        } else if ("expired".equals(filter)) {
            promotions = promotionService.getExpiredPromotions();
            model.addAttribute("filter", "expired");
            model.addAttribute("filterText", "Đã kết thúc");
        } else if ("all".equals(filter)) {
            promotions = promotionService.getAllPromotions();
            model.addAttribute("filter", "all");
            model.addAttribute("filterText", "Tất cả");
        } else {
            promotions = promotionService.getAllActivePromotions();
            model.addAttribute("filter", "active");
            model.addAttribute("filterText", "Đang diễn ra");
        }
        
        model.addAttribute("promotions", promotions);
        
        Optional<Integer> userIdOpt = getCurrentUserId();
        boolean isAuthenticated = userIdOpt.isPresent();
        model.addAttribute("isAuthenticated", isAuthenticated);
        
        if (isAuthenticated && userIdOpt.isPresent()) {
            Integer userId = userIdOpt.get();
            java.util.Map<Integer, Boolean> claimedMap = new java.util.HashMap<>();
            for (PromotionListDTO promo : promotions) {
                try {
                    // Check cả CLAIMED và USED để xem user đã nhận hoặc sử dụng mã chưa
                    List<PromotionCode> claimedOrUsedCodes = promotionCodeRepository.findClaimedOrUsedCodesByCampaignIdAndUserId(promo.getId(), userId);
                    claimedMap.put(promo.getId(), !claimedOrUsedCodes.isEmpty());
                } catch (Exception e) {
                    claimedMap.put(promo.getId(), false);
                }
            }
            model.addAttribute("claimedMap", claimedMap);
        }
        
        return "promotion/promotions-list";
    }
    
    @GetMapping("/promotions/{id}")
    public String promotionDetail(@PathVariable Integer id, Model model) {
        try {
            Optional<PromotionDetailDTO> promotionOpt = promotionService.getPromotionDetailById(id);
            
            if (promotionOpt.isEmpty()) {
                return "redirect:/promotions";
            }
            
            PromotionDetailDTO promotion = promotionOpt.get();
            model.addAttribute("promotion", promotion);
            
            Optional<Integer> userIdOpt = getCurrentUserId();
            boolean isAuthenticated = userIdOpt.isPresent();
            model.addAttribute("isAuthenticated", isAuthenticated);
            
            boolean hasClaimed = false;
            if (isAuthenticated && userIdOpt.isPresent()) {
                try {
                    Integer userId = userIdOpt.get();
                    // Check cả CLAIMED và USED để xem user đã nhận hoặc sử dụng mã chưa
                    List<PromotionCode> claimedOrUsedCodes = promotionCodeRepository.findClaimedOrUsedCodesByCampaignIdAndUserId(id, userId);
                    hasClaimed = !claimedOrUsedCodes.isEmpty();
                } catch (Exception e) {
                }
            }
            model.addAttribute("hasClaimed", hasClaimed);
            
            return "promotion/promotion-detail";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/promotions";
        }
    }
    
    @PostMapping("/promotions/{id}/claim")
    public String claimPromotion(@PathVariable Integer id, 
                                 RedirectAttributes redirectAttributes,
                                 @RequestParam(required = false, defaultValue = "active") String filter) {
        Optional<Integer> userIdOpt = getCurrentUserId();
        
        if (userIdOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng đăng nhập để lấy mã khuyến mãi");
            return "redirect:/login?redirect=/promotions/" + id;
        }
        
        try {
            Integer userId = userIdOpt.get();
            String codeValue = promotionClaimService.claimPromotionCode(id, userId);
            redirectAttributes.addFlashAttribute("success", "Bạn đã lấy mã khuyến mãi thành công: " + codeValue);
            redirectAttributes.addFlashAttribute("claimedCode", codeValue);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        
        String redirectUrl = "/promotions";
        if (filter != null && !filter.isEmpty()) {
            redirectUrl += "?filter=" + filter;
        }
        return "redirect:" + redirectUrl;
    }
}

