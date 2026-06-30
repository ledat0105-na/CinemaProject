package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.PromotionCode;
import hunglcb.example.module5.enums.PromotionCodeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PromotionCodeRepository extends JpaRepository<PromotionCode, Integer> {

    Optional<PromotionCode> findByCodeValue(String codeValue);

    List<PromotionCode> findByCampaignId(Integer campaignId);

    @Query("SELECT COUNT(pc) FROM PromotionCode pc WHERE pc.campaign.id = :campaignId AND pc.status = 'AVAILABLE'")
    Long countAvailableCodesByCampaignId(Integer campaignId);

    @Query("SELECT COUNT(pc) FROM PromotionCode pc WHERE pc.campaign.id = :campaignId AND (pc.status = 'CLAIMED' OR pc.status = 'USED')")
    Long countClaimedCodesByCampaignId(Integer campaignId);

    @Query("SELECT pc FROM PromotionCode pc WHERE pc.campaign.id = :campaignId AND pc.status = :status")
    List<PromotionCode> findByCampaignIdAndStatus(Integer campaignId, PromotionCodeStatus status);

    @Query("SELECT pc FROM PromotionCode pc WHERE pc.usedByUser.id = :userId AND (pc.status = 'CLAIMED' OR pc.status = 'USED') ORDER BY pc.usedAt DESC")
    List<PromotionCode> findByUserIdOrderByUsedAtDesc(Integer userId);

    @Query("SELECT pc FROM PromotionCode pc WHERE pc.usedByUser.id = :userId AND pc.status = 'CLAIMED' ORDER BY pc.usedAt DESC")
    List<PromotionCode> findClaimedCodesByUserId(Integer userId);

    @Query("SELECT pc FROM PromotionCode pc WHERE pc.campaign.id = :campaignId AND pc.usedByUser.id = :userId AND pc.status = 'CLAIMED' ORDER BY pc.usedAt DESC")
    List<PromotionCode> findClaimedCodesByCampaignIdAndUserId(Integer campaignId, Integer userId);

    @Query("SELECT pc FROM PromotionCode pc WHERE pc.campaign.id = :campaignId AND pc.usedByUser.id = :userId AND (pc.status = 'CLAIMED' OR pc.status = 'USED') ORDER BY pc.usedAt DESC")
    List<PromotionCode> findClaimedOrUsedCodesByCampaignIdAndUserId(Integer campaignId, Integer userId);

    @Query("""
        SELECT pc FROM PromotionCode pc
        JOIN FETCH pc.campaign c
        WHERE pc.codeValue = :codeValue
        """)
    Optional<PromotionCode> findCodeWithCampaign(String codeValue);

    Optional<PromotionCode> findByCodeValueAndUsedByUser_Id(
            String codeValue, Integer userId
    );

    void deleteByCampaignId(Integer campaignId);

    @Modifying
    @Query("DELETE FROM PromotionCode pc WHERE pc.campaign.id = :campaignId AND pc.status = 'AVAILABLE'")
    void deleteAvailableCodesByCampaignId(@Param("campaignId") Integer campaignId);
}
