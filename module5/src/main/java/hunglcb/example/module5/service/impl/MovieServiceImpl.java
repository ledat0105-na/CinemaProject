package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.dto.response.MovieDTO;
import hunglcb.example.module5.entity.Movie;
import hunglcb.example.module5.enums.MovieStatus;
import hunglcb.example.module5.repository.MovieRepository;
import hunglcb.example.module5.service.IMovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MovieServiceImpl implements IMovieService {

    @Autowired
    private MovieRepository movieRepository;

    @Override
    public List<MovieDTO> getMoviesByStatus(MovieStatus status) {
        LocalDate today = LocalDate.now();
        List<Movie> movies;

        if (status == MovieStatus.NOW_SHOWING) {
            // Phim đang chiếu: startDate <= today <= endDate hoặc startDate <= today và endDate null
            movies = movieRepository.findAll().stream()
                    .filter(m -> m.getStartDate() != null
                            && !m.getStartDate().isAfter(today)
                            && (m.getEndDate() == null || !m.getEndDate().isBefore(today)))
                    .collect(Collectors.toList());
        } else if (status == MovieStatus.COMING_SOON) {
            // Phim sắp chiếu: startDate > today
            movies = movieRepository.findAll().stream()
                    .filter(m -> m.getStartDate() != null && m.getStartDate().isAfter(today))
                    .collect(Collectors.toList());
        } else {
            // STOPPED hoặc khác: endDate < today
            movies = movieRepository.findAll().stream()
                    .filter(m -> m.getEndDate() != null && m.getEndDate().isBefore(today))
                    .collect(Collectors.toList());
        }

        return movies.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<MovieDTO> getAllMovies() {
        List<Movie> movies = movieRepository.findAll();
        return movies.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public MovieDTO getMovieById(Integer id) {
        Movie movie = movieRepository.findById(id).orElse(null);
        return toDto(movie);
    }

    private MovieDTO toDto(Movie movie) {
        if (movie == null) {
            return null;
        }

        return MovieDTO.builder()
                .id(movie.getId())
                .title(movie.getTitle())
                .description(movie.getDescription())
                .director(movie.getDirector())
                .actor(movie.getActor())
                .brand(movie.getBrand())
                .durationMinutes(movie.getDurationMinutes())
                .releaseDate(movie.getReleaseDate())
                .posterUrl(movie.getPosterUrl())
                .trailerUrl(movie.getTrailerUrl())
                .language(movie.getLanguage())
                .status(null) // Status đã được loại bỏ, chỉ xét từ startDate và endDate
                .build();
    }

    @Override
    public List<Movie> getNowPlayingMovies() {
        return movieRepository.findAll();
    }


//    @Override
//    public Movie getMovieById(Integer id) {
//        return movieRepository.findById(id).orElseThrow(() -> new RuntimeException("Movie not found"));
//    }

    @Override
    public List<Movie> getMoviesWithShowtimesByDate(LocalDate date) {
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.atStartOfDay().plusDays(1);
        return movieRepository.findNowShowingMoviesWithFilteredShowtimes(startOfDay, endOfDay);
    }
}


