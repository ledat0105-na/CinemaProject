package hunglcb.example.module5.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShowtimeDetailDTO {
    private Integer id;
    private String movieTitle;
    private String posterUrl;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal basePrice;
    private BigDecimal copiedDaySurcharge;
    private BigDecimal copiedFormatSurcharge;
    private Boolean active;
    private RoomDTO room;
    private MovieDTO movie;
    private String cinemaName;
    private String cinemaAddress;
    private String roomName;
    private String formatName;
    private DayTypeDTO dayType;
}
