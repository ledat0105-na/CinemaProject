package hunglcb.example.module5.dto.request;

import hunglcb.example.module5.entity.Movie;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class MovieShowtimeDTO {
    Movie movie;
    List<ShowtimeGroupDTO> formats;
}
