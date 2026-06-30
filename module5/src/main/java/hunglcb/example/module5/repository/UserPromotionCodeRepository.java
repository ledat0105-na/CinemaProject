package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.UserPromotionCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserPromotionCodeRepository extends JpaRepository<UserPromotionCode, Integer> {
    
    List<UserPromotionCode> findByUserIdOrderByClaimedAtDesc(Integer userId);
    
    Optional<UserPromotionCode> findByUserIdAndPromotionCodeId(Integer userId, Integer promotionCodeId);
    
    @Query("SELECT upc FROM UserPromotionCode upc WHERE upc.user.id = :userId AND upc.isUsed = false ORDER BY upc.claimedAt DESC")
    List<UserPromotionCode> findAvailableCodesByUserId(Integer userId);
}

