package hunglcb.example.module5.dto.response;

import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CinemaShowtimeGroupDTO {
    private Integer cinemaId;
    private String cinemaName;
    private String cinemaAddress;
    // Map: date -> list of showtimes
    private Map<LocalDate, List<ShowtimeDetailDTO>> showtimesByDate;
}

