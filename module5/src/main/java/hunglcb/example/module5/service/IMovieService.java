package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.Movie;
import hunglcb.example.module5.dto.response.MovieDTO;
import hunglcb.example.module5.enums.MovieStatus;

import java.time.LocalDate;
import java.util.List;

public interface IMovieService {
    List<Movie> getNowPlayingMovies();
//    Movie getMovieById(Long id);
    List<Movie> getMoviesWithShowtimesByDate(LocalDate date);

    List<MovieDTO> getMoviesByStatus(MovieStatus status);

    List<MovieDTO> getAllMovies();

    MovieDTO getMovieById(Integer id);

}


