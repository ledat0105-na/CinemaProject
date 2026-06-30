package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.Booking;
import hunglcb.example.module5.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Integer> {
    Optional<Payment> findFirstByBookingIdOrderByPaymentTimeDesc(Integer bookingId);
    Payment findTopByBookingOrderByIdDesc(Booking booking);
    Optional<Payment> findByTransactionCode(String transactionCode);
}
