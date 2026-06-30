package hunglcb.example.module5.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ShowtimeDTO {
    Integer id;
    LocalTime time;
    String cinemaName;
    String roomName;
}
