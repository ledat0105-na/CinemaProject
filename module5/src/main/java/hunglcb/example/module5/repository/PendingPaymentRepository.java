package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.PendingPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PendingPaymentRepository extends JpaRepository<PendingPayment, Long> {
    
    Optional<PendingPayment> findByOrderIdAndStatus(String orderId, String status);
    
    Optional<PendingPayment> findByOrderId(String orderId);
    
    List<PendingPayment> findByStatusAndExpiresAtBefore(String status, LocalDateTime dateTime);
    
    // Tìm pending payments chưa expired cho 1 showtime
    List<PendingPayment> findByShowtimeIdAndStatusAndExpiresAtAfter(
        Integer showtimeId, String status, LocalDateTime dateTime);
}

