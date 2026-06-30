//package hunglcb.example.module5.service;
//
//import hunglcb.example.module5.dto.response.MovieDTO;
//import hunglcb.example.module5.entity.Movie;
//import hunglcb.example.module5.enums.MovieStatus;
//import hunglcb.example.module5.repository.MovieRepository;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//
//import java.time.LocalDate;
//import java.time.LocalDateTime;
//import java.util.List;
//
//@Service
//public class MovieServiceImpl implements IMovieService {
//
//    private MovieRepository movieRepository;
//    @Autowired
//    public MovieServiceImpl(MovieRepository movieRepository) {
//        this.movieRepository = movieRepository;
//    }
//
//    @Override
//    public List<Movie> getNowPlayingMovies() {
//        return movieRepository.findAll();
//    }
//
//    @Override
//    public Movie getMovieById(Long id) {
//        return movieRepository.findById(id).orElseThrow(() -> new RuntimeException("Movie not found"));
//    }
//
//    @Override
//    public List<Movie> getMoviesWithShowtimesByDate(LocalDate date) {
//        LocalDateTime startOfDay = date.atStartOfDay();
//        LocalDateTime endOfDay = date.atStartOfDay().plusDays(1);
//        return movieRepository.findNowShowingMoviesWithFilteredShowtimes(startOfDay, endOfDay);
//    }
//
//    @Override
//    public List<MovieDTO> getMoviesByStatus(MovieStatus status) {
//        return List.of();
//    }
//
//    @Override
//    public List<MovieDTO> getAllMovies() {
//        return List.of();
//    }
//
//    @Override
//    public MovieDTO getMovieById(Integer id) {
//        return null;
//    }
//}
