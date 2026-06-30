package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.PromotionCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PromotionRepository extends JpaRepository<PromotionCode, Integer> {
    Optional<PromotionCode> findByCodeValue(String codeValue);
}
