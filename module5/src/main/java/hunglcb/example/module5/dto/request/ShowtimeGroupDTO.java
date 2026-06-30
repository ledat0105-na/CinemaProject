package hunglcb.example.module5.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ShowtimeGroupDTO {
    String formatName;
    List<ShowtimeDTO> showtimes;
}
