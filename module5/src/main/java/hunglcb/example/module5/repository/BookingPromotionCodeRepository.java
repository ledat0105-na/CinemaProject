package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.BookingPromotionCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface BookingPromotionCodeRepository extends JpaRepository<BookingPromotionCode, Long> {
    boolean existsByBooking_Id(Integer bookingId);
    @Query("""
        select coalesce(sum(bpc.discountAmount), 0)
        from BookingPromotionCode bpc
        where bpc.booking.id = :bookingId
    """)
    BigDecimal getTotalDiscountByBookingId(@Param("bookingId") Integer bookingId);
}
