package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.EmailOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Integer> {
    Optional<EmailOtp> findTopByEmailAndPurposeOrderByIdDesc(String email, String purpose);

}

