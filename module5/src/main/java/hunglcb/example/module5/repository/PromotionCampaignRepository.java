package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.PromotionCampaign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PromotionCampaignRepository extends JpaRepository<PromotionCampaign, Integer> {

    @Query("SELECT p FROM PromotionCampaign p WHERE p.active = true " +
           "AND p.startDate <= :now AND p.endDate >= :now " +
           "ORDER BY p.startDate DESC")
    List<PromotionCampaign> findActivePromotions(LocalDateTime now);
    
    List<PromotionCampaign> findByActiveTrueOrderByStartDateDesc();
    
    List<PromotionCampaign> findAllByOrderByStartDateDesc();
    
    org.springframework.data.domain.Page<PromotionCampaign> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String name, String description, org.springframework.data.domain.Pageable pageable);
}

