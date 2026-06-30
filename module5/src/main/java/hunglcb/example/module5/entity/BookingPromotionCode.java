package hunglcb.example.module5.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "booking_promotion_codes", schema = "cinema_db")
public class BookingPromotionCode {

    @EmbeddedId
    private BookingPromotionCodeId id;

    @ManyToOne
    @MapsId("bookingId")
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne
    @MapsId("promotionCodeId")
    @JoinColumn(name = "promotion_code_id", nullable = false)
    private PromotionCode promotionCode;

    @Column(name = "discount_amount", precision = 10, scale = 2)
    private BigDecimal discountAmount;
}


