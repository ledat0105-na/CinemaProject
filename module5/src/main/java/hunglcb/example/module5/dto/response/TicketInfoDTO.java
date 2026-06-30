package hunglcb.example.module5.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketInfoDTO {

    private Integer bookingId;
    private Integer ticketId;

    private String movieTitle;
    private String posterUrl;
    private String formatName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String roomName;
    private String cinemaName;

    private List<SeatDTO> seats;   // <<< CHÍNH SỬA TẠI ĐÂY
    private Integer ticketCount;

    private BigDecimal subtotal;
    private BigDecimal discount;
    private Integer pointsRedeemed;
    private BigDecimal total;

    private String customerName;
    private String customerPhone;
    private String customerEmail;

    private MemberInfoDTO member;

    private Boolean scanned;
}
