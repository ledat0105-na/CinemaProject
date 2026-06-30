package hunglcb.example.module5.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingDetailDTO {
    private Integer bookingId;
    private String membershipCode;
    private String customerName;
    private String customerPhone;
    private String movieTitle;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Boolean scanned;
}
