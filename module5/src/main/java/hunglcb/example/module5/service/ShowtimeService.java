package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.MovieShowtimeDTO;
import hunglcb.example.module5.dto.request.ShowtimeDTO;
import hunglcb.example.module5.dto.request.ShowtimeGroupDTO;
import hunglcb.example.module5.entity.Movie;
import hunglcb.example.module5.entity.Showtime;
import hunglcb.example.module5.repository.MovieRepository;
import hunglcb.example.module5.repository.ShowtimeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShowtimeService {

    private final ShowtimeRepository showtimeRepository;
    private final MovieRepository movieRepository;

    // Lấy danh sách ngày có suất chiếu (từ hôm qua tới 14 ngày sau)
    public List<LocalDate> getAvailableDates() {
        LocalDateTime start = LocalDate.now().minusDays(1).atStartOfDay();        // 00:00:00
        LocalDateTime end = LocalDate.now().plusDays(14).atTime(23, 59, 59);      // 23:59:59

        return showtimeRepository.findDistinctShowtimeDates(start, end);
    }

    public List<MovieShowtimeDTO> getMoviesWithShowtimesByDate(LocalDate date) {
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.atTime(23, 59, 59);

        List<Showtime> showtimes = showtimeRepository
                .findByStartTimeBetweenAndActiveTrue(startOfDay, endOfDay);

        return showtimes.stream()
                // Nhóm theo Movie ID thay vì Object để tránh lỗi tham chiếu
                .collect(Collectors.groupingBy(s -> s.getMovieAvailableFormat().getMovie().getId()))
                .values().stream()
                .map(movieGroup -> {
                    Movie movie = movieGroup.get(0).getMovieAvailableFormat().getMovie();

                    List<ShowtimeGroupDTO> groups = movieGroup.stream()
                            .collect(Collectors.groupingBy(s -> s.getMovieAvailableFormat().getFormat().getName()))
                            .entrySet().stream()
                            .map(e -> new ShowtimeGroupDTO(
                                    e.getKey(),
                                    e.getValue().stream()
                                            .sorted(Comparator.comparing(Showtime::getStartTime))
                                            .map(s -> new ShowtimeDTO(
                                                    s.getId(),
                                                    s.getStartTime().toLocalTime(),
                                                    s.getRoom().getCinema().getName(),
                                                    s.getRoom().getName()
                                            ))
                                            .collect(Collectors.toList())
                            ))
                            .collect(Collectors.toList());

                    return new MovieShowtimeDTO(movie, groups);
                })
                .sorted(Comparator.comparing(m -> m.getMovie().getTitle()))
                .collect(Collectors.toList());
    }
}
