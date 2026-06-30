package hunglcb.example.module5.dto.response;

import hunglcb.example.module5.enums.BookingStatus;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BookingRequest {
    private LocalDateTime bookingDate;
    private BigDecimal totalPrice;
    private BookingStatus status;

}
