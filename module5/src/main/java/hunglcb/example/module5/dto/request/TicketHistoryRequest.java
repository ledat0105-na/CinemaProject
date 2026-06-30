package hunglcb.example.module5.dto.request;

import hunglcb.example.module5.enums.BookingStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketHistoryRequest {
    private String title;
    private LocalDateTime startTime;
    private BigDecimal totalPrice;
    private BookingStatus status;
}
