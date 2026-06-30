package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.PromotionCampaignRequestDTO;
import hunglcb.example.module5.dto.response.PromotionListDTO;
import org.springframework.data.domain.Page;

import java.util.List;

public interface IPromotionCampaignService {
    PromotionListDTO createPromotionCampaign(PromotionCampaignRequestDTO dto);
    PromotionListDTO updatePromotionCampaign(Integer id, PromotionCampaignRequestDTO dto);
    PromotionListDTO getPromotionCampaignById(Integer id);
    void deletePromotionCampaign(Integer id);
    Page<PromotionListDTO> getPromotionCampaignsPaged(
            String search,
            int page,
            int size,
            String sortBy,
            String sortDir
    );
    List<PromotionListDTO> getAllPromotionCampaigns();
    PromotionCampaignRequestDTO toRequestDTO(PromotionListDTO responseDTO);
}

