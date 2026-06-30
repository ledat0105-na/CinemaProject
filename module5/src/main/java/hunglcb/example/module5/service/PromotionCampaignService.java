package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.PromotionCampaignRequestDTO;
import hunglcb.example.module5.dto.response.PromotionListDTO;
import hunglcb.example.module5.entity.PromotionCampaign;
import hunglcb.example.module5.repository.PromotionCampaignRepository;
import hunglcb.example.module5.repository.PromotionCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PromotionCampaignService implements IPromotionCampaignService {

    private final PromotionCampaignRepository promotionCampaignRepository;
    private final PromotionCodeRepository promotionCodeRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    @Transactional
    public PromotionListDTO createPromotionCampaign(PromotionCampaignRequestDTO dto) {
        PromotionCampaign campaign = PromotionCampaign.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .discountPercentage(dto.getDiscountPercentage())
                .discountAmount(dto.getDiscountAmount())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .totalQuantity(dto.getTotalQuantity() != null ? dto.getTotalQuantity() : 0)
                .imageUrl(dto.getImageUrl())
                .active(dto.getActive() != null ? dto.getActive() : true)
                .amount(dto.getTotalQuantity() != null ? dto.getTotalQuantity() : 0)
                .codePrefix(dto.getCodePrefix())
                .build();

        PromotionCampaign saved = promotionCampaignRepository.save(campaign);
        return mapToPromotionListDTO(saved);
    }


    @Override
    @Transactional
    public PromotionListDTO updatePromotionCampaign(Integer id, PromotionCampaignRequestDTO dto) {
        PromotionCampaign campaign = promotionCampaignRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đợt khuyến mãi với ID: " + id));

        campaign.setName(dto.getName());
        campaign.setDescription(dto.getDescription());
        campaign.setDiscountPercentage(dto.getDiscountPercentage());
        campaign.setDiscountAmount(dto.getDiscountAmount());
        campaign.setStartDate(dto.getStartDate());
        campaign.setEndDate(dto.getEndDate());
        campaign.setTotalQuantity(
                dto.getTotalQuantity() != null ? dto.getTotalQuantity() : campaign.getTotalQuantity());
        campaign.setAmount(dto.getTotalQuantity() != null ? dto.getTotalQuantity() : campaign.getAmount());
        campaign.setCodePrefix(dto.getCodePrefix());

        if (dto.getImageUrl() != null) {
            campaign.setImageUrl(dto.getImageUrl());
        }

        if (dto.getActive() != null) {
            campaign.setActive(dto.getActive());
        }

        PromotionCampaign updated = promotionCampaignRepository.save(campaign);
        return mapToPromotionListDTO(updated);
    }

    @Override
    public PromotionListDTO getPromotionCampaignById(Integer id) {
        PromotionCampaign campaign = promotionCampaignRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đợt khuyến mãi với ID: " + id));
        return mapToPromotionListDTO(campaign);
    }

    @Override
    @Transactional
    public void deletePromotionCampaign(Integer id) {
        PromotionCampaign campaign = promotionCampaignRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đợt khuyến mãi với ID: " + id));

        Long claimedCount = promotionCodeRepository.countClaimedCodesByCampaignId(id);
        if (claimedCount == null) {
            claimedCount = 0L;
        }

        if (claimedCount > 0) {
            throw new RuntimeException("Không thể xóa đợt khuyến mãi này vì đã có " + claimedCount + " người dùng đã lấy mã.");
        }

        promotionCodeRepository.deleteAvailableCodesByCampaignId(id);
        promotionCampaignRepository.delete(campaign);
    }

    @Override
    public Page<PromotionListDTO> getPromotionCampaignsPaged(
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<PromotionCampaign> campaignPage;

        if (search != null && !search.trim().isEmpty()) {
            campaignPage = promotionCampaignRepository.findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                    search.trim(), search.trim(), pageable);
        } else {
            campaignPage = promotionCampaignRepository.findAll(pageable);
        }

        return campaignPage.map(this::mapToPromotionListDTO);
    }

    @Override
    public List<PromotionListDTO> getAllPromotionCampaigns() {
        List<PromotionCampaign> campaigns = promotionCampaignRepository.findAllByOrderByStartDateDesc();
        return campaigns.stream()
                .map(this::mapToPromotionListDTO)
                .collect(Collectors.toList());
    }

    @Override
    public PromotionCampaignRequestDTO toRequestDTO(PromotionListDTO responseDTO) {
        PromotionCampaign campaign = promotionCampaignRepository.findById(responseDTO.getId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy đợt khuyến mãi với ID: " + responseDTO.getId()));
        
        return PromotionCampaignRequestDTO.builder()
                .id(responseDTO.getId())
                .name(responseDTO.getName())
                .description(responseDTO.getDescription())
                .discountPercentage(responseDTO.getDiscountPercentage())
                .discountAmount(responseDTO.getDiscountAmount())
                .startDate(responseDTO.getStartDate())
                .endDate(responseDTO.getEndDate())
                .totalQuantity(responseDTO.getTotalQuantity())
                .imageUrl(responseDTO.getImageUrl())
                .active(responseDTO.getIsActive())
                .codePrefix(campaign.getCodePrefix())
                .build();
    }

    private PromotionListDTO mapToPromotionListDTO(PromotionCampaign promotion) {
        String discountDisplay = formatDiscount(promotion.getDiscountPercentage(), promotion.getDiscountAmount());
        String dateRangeDisplay = formatDateRange(promotion.getStartDate(), promotion.getEndDate());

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

        LocalDateTime now = LocalDateTime.now();
        String campaignStatus;

        if (now.isBefore(promotion.getStartDate())) {
            campaignStatus = "UPCOMING";
        } else if (now.isAfter(promotion.getEndDate())) {
            campaignStatus = "ENDED";
        } else {
            campaignStatus = "ONGOING";
        }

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
                .claimedCodesCount(claimedCount)
                .codeStatusText(codeStatusText)
                .isOutOfStock(isOutOfStock)
                .imageUrl(promotion.getImageUrl())
                .campaignStatus(campaignStatus)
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
        if (amount == null)
            return "0";
        return String.format("%,.0f", amount.doubleValue());
    }

    private String formatDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return startDate.format(DATE_FORMATTER) + " - " + endDate.format(DATE_FORMATTER);
    }
}
