package hunglcb.example.module5.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoomDTO {
    private Integer id;
    private String name;
    private Integer capacity;
    private CinemaDTO cinema;
}
