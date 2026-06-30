package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.response.PromotionDetailDTO;
import hunglcb.example.module5.dto.response.PromotionListDTO;
import hunglcb.example.module5.entity.PromotionCampaign;
import hunglcb.example.module5.repository.PromotionCampaignRepository;
import hunglcb.example.module5.repository.PromotionCodeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PromotionService {

    @Autowired
    private PromotionCampaignRepository promotionCampaignRepository;

    @Autowired
    private PromotionCodeRepository promotionCodeRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public List<PromotionListDTO> getUpcomingPromotions() {
        try {
            LocalDateTime now = LocalDateTime.now();
            List<PromotionCampaign> allPromotions = promotionCampaignRepository.findAll();

            if (allPromotions.isEmpty()) {
                return List.of();
            }

            List<PromotionCampaign> upcomingPromotions = allPromotions.stream()
                    .filter(p -> {
                        return p.getStartDate() != null && p.getStartDate().isAfter(now);
                    })
                    .collect(Collectors.toList());

            return upcomingPromotions.stream()
                    .map(this::mapToPromotionListDTO)
                    .sorted((p1, p2) -> {
                        if (p1.getStartDate() != null && p2.getStartDate() != null) {
                            return p1.getStartDate().compareTo(p2.getStartDate());
                        }
                        return 0;
                    })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
            return List.of();
        }
    }

    public List<PromotionListDTO> getAllActivePromotions() {
        try {
            LocalDateTime now = LocalDateTime.now();
            List<PromotionCampaign> allPromotions = promotionCampaignRepository.findAll();

            if (allPromotions.isEmpty()) {
                return List.of();
            }

            List<PromotionCampaign> activePromotions = allPromotions.stream()
                    .filter(p -> {
                        boolean hasStarted = p.getStartDate() == null || p.getStartDate().isBefore(now) || p.getStartDate().isEqual(now);
                        boolean hasNotEnded = p.getEndDate() == null || p.getEndDate().isAfter(now) || p.getEndDate().isEqual(now);
                        return hasStarted && hasNotEnded;
                    })
                    .collect(Collectors.toList());

            return activePromotions.stream()
                    .map(this::mapToPromotionListDTO)
                    .sorted((p1, p2) -> {
                        if (p1.getIsOutOfStock() && !p2.getIsOutOfStock()) {
                            return 1;
                        } else if (!p1.getIsOutOfStock() && p2.getIsOutOfStock()) {
                            return -1;
                        }
                        return 0;
                    })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
            return List.of();
        }
    }

    public List<PromotionListDTO> getExpiredPromotions() {
        try {
            LocalDateTime now = LocalDateTime.now();
            List<PromotionCampaign> allPromotions = promotionCampaignRepository.findAll();

            if (allPromotions.isEmpty()) {
                return List.of();
            }

            List<PromotionCampaign> expiredPromotions = allPromotions.stream()
                    .filter(p -> p.getEndDate() != null && p.getEndDate().isBefore(now))
                    .collect(Collectors.toList());

            return expiredPromotions.stream()
                    .map(this::mapToPromotionListDTO)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
            return List.of();
        }
    }

    public List<PromotionListDTO> getAllPromotions() {
        try {
            List<PromotionCampaign> promotions = promotionCampaignRepository.findByActiveTrueOrderByStartDateDesc();
            if (promotions.isEmpty()) {
                promotions = promotionCampaignRepository.findAllByOrderByStartDateDesc();
            }

            if (promotions.isEmpty()) {
                promotions = promotionCampaignRepository.findAll();
            }

            List<PromotionListDTO> result = promotions.stream()
                    .map(this::mapToPromotionListDTO)
                    .sorted((p1, p2) -> {
                        if (p1.getIsOutOfStock() && !p2.getIsOutOfStock()) {
                            return 1;
                        } else if (!p1.getIsOutOfStock() && p2.getIsOutOfStock()) {
                            return -1;
                        }
                        return 0;
                    })
                    .collect(Collectors.toList());

            return result;
        } catch (Exception e) {
            e.printStackTrace();
            try {
                List<PromotionCampaign> allPromotions = promotionCampaignRepository.findAll();
                return allPromotions.stream()
                        .map(this::mapToPromotionListDTO)
                        .collect(Collectors.toList());
            } catch (Exception ex) {
                ex.printStackTrace();
                return List.of();
            }
        }
    }

    public Optional<PromotionDetailDTO> getPromotionDetailById(Integer id) {
        try {
            return promotionCampaignRepository.findById(id)
                    .map(this::mapToPromotionDetailDTO);
        } catch (Exception e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    private PromotionListDTO mapToPromotionListDTO(PromotionCampaign promotion) {
        String discountDisplay = formatDiscount(promotion.getDiscountPercentage(), promotion.getDiscountAmount());
        String dateRangeDisplay = formatDateRange(promotion.getStartDate(), promotion.getEndDate());

        // Tính số mã còn lại = amount - số mã đã claim
        Long claimedCount = 0L;
        try {
            claimedCount = promotionCodeRepository.countClaimedCodesByCampaignId(promotion.getId());
            if (claimedCount == null) {
                claimedCount = 0L;
            }
        } catch (Exception e) {
            claimedCount = 0L;
        }
        
        Integer amount = promotion.getAmount() != null ? promotion.getAmount() : 0;
        Long availableCount = Math.max(0L, (long) amount - claimedCount);

        boolean isOutOfStock = availableCount <= 0;
        String codeStatusText = isOutOfStock ? "Hết mã" : "Còn mã";

        String campaignStatus = calculateCampaignStatus(promotion);

        Boolean active = promotion.getActive();
        return PromotionListDTO.builder()
                .id(promotion.getId())
                .name(promotion.getName())
                .description(promotion.getDescription())
                .discountPercentage(promotion.getDiscountPercentage())
                .discountAmount(promotion.getDiscountAmount())
                .startDate(promotion.getStartDate())
                .endDate(promotion.getEndDate())
                .totalQuantity(promotion.getTotalQuantity())
                .isActive(active != null ? active : true)
                .discountDisplay(discountDisplay)
                .dateRangeDisplay(dateRangeDisplay)
                .availableCodesCount(availableCount)
                .codeStatusText(codeStatusText)
                .isOutOfStock(isOutOfStock)
                .imageUrl(promotion.getImageUrl())
                .campaignStatus(campaignStatus)
                .build();
    }

    private String calculateCampaignStatus(PromotionCampaign promotion) {
        if (promotion == null) {
            return "ENDED";
        }
        LocalDateTime now = LocalDateTime.now();
        
        if (promotion.getStartDate() != null && promotion.getStartDate().isAfter(now)) {
            return "UPCOMING";
        } else if (promotion.getEndDate() != null && promotion.getEndDate().isBefore(now)) {
            return "ENDED";
        } else {
            return "ONGOING";
        }
    }

    private PromotionDetailDTO mapToPromotionDetailDTO(PromotionCampaign promotion) {
        String discountDisplay = formatDiscount(promotion.getDiscountPercentage(), promotion.getDiscountAmount());
        String startDateDisplay = promotion.getStartDate().format(DATETIME_FORMATTER);
        String endDateDisplay = promotion.getEndDate().format(DATETIME_FORMATTER);
        String dateRangeDisplay = formatDateRange(promotion.getStartDate(), promotion.getEndDate());
        boolean isCurrentlyActive = isPromotionActive(promotion);
        String statusText = isCurrentlyActive ? "Đang diễn ra" : "Đã kết thúc";

        // Tính số mã còn lại = amount - số mã đã claim
        Long claimedCount = 0L;
        try {
            claimedCount = promotionCodeRepository.countClaimedCodesByCampaignId(promotion.getId());
            if (claimedCount == null) {
                claimedCount = 0L;
            }
        } catch (Exception e) {
            claimedCount = 0L;
        }
        
        Integer amount = promotion.getAmount() != null ? promotion.getAmount() : 0;
        Long availableCount = Math.max(0L, (long) amount - claimedCount);

        boolean isOutOfStock = availableCount <= 0;
        String codeStatusText = isOutOfStock ? "Hết mã" : "Còn mã";

        Boolean active = promotion.getActive();
        return PromotionDetailDTO.builder()
                .id(promotion.getId())
                .name(promotion.getName())
                .description(promotion.getDescription())
                .discountPercentage(promotion.getDiscountPercentage())
                .discountAmount(promotion.getDiscountAmount())
                .startDate(promotion.getStartDate())
                .endDate(promotion.getEndDate())
                .totalQuantity(promotion.getTotalQuantity())
                .isActive(active != null ? active : true)
                .discountDisplay(discountDisplay)
                .startDateDisplay(startDateDisplay)
                .endDateDisplay(endDateDisplay)
                .dateRangeDisplay(dateRangeDisplay)
                .isCurrentlyActive(isCurrentlyActive)
                .statusText(statusText)
                .availableCodesCount(availableCount)
                .codeStatusText(codeStatusText)
                .isOutOfStock(isOutOfStock)
                .imageUrl(promotion.getImageUrl())
                .build();
    }

    private String formatDiscount(Integer discountPercentage, BigDecimal discountAmount) {
        if (discountPercentage != null && discountPercentage > 0) {
            return discountPercentage + "%";
        } else if (discountAmount != null && discountAmount.compareTo(BigDecimal.ZERO) > 0) {
            return formatCurrency(discountAmount) + " VNĐ";
        }
        return "Khuyến mãi";
    }

    private String formatCurrency(BigDecimal amount) {
        if (amount == null) return "0";
        return String.format("%,.0f", amount.doubleValue());
    }

    private String formatDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return startDate.format(DATE_FORMATTER) + " - " + endDate.format(DATE_FORMATTER);
    }

    private boolean isPromotionActive(PromotionCampaign promotion) {
        if (promotion == null) {
            return false;
        }
        Boolean active = promotion.getActive();
        if (active == null || !active) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        return !now.isBefore(promotion.getStartDate()) && !now.isAfter(promotion.getEndDate());
    }
}

