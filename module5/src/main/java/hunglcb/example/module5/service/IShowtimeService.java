package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.response.CinemaShowtimeGroupDTO;
import hunglcb.example.module5.dto.response.ShowtimeDTO;

import java.time.LocalDate;
import java.util.List;
import hunglcb.example.module5.dto.response.ShowtimeDetailDTO;

public interface IShowtimeService {


    List<LocalDate> getShowDatesByMovieAndCinema(Integer movieId, Integer cinemaId);

    List<ShowtimeDTO> getShowtimesByMovieCinemaAndDate(Integer movieId, Integer cinemaId, LocalDate showDate);

    List<CinemaShowtimeGroupDTO> getShowtimesGroupedByCinemaAndDate(Integer movieId);
    ShowtimeDetailDTO findShowtimeDetailById(Integer id);
}
