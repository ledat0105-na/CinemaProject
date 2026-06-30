package hunglcb.example.module5.entity;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
@Getter
@Setter
public class    BookingPromotionCodeId implements Serializable {

    private Integer bookingId;
    private Integer promotionCodeId;

    public BookingPromotionCodeId() {
    }

    public BookingPromotionCodeId(Integer bookingId, Integer promotionCodeId) {
        this.bookingId = bookingId;
        this.promotionCodeId = promotionCodeId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BookingPromotionCodeId)) return false;
        BookingPromotionCodeId that = (BookingPromotionCodeId) o;
        return Objects.equals(bookingId, that.bookingId)
                && Objects.equals(promotionCodeId, that.promotionCodeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bookingId, promotionCodeId);
    }
}


