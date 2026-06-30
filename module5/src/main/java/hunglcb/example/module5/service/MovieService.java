package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.Movie;
import hunglcb.example.module5.entity.MovieAvailableFormat;
import hunglcb.example.module5.entity.Showtime;
import hunglcb.example.module5.repository.IMovieRepository;
import hunglcb.example.module5.repository.MovieAvailableFormatRepository;
import hunglcb.example.module5.repository.ShowtimeRepository;
import hunglcb.example.module5.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class MovieService {

    @Autowired
    private IMovieRepository movieRepository;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private MovieAvailableFormatRepository movieAvailableFormatRepository;

    /**
     * Lấy tất cả phim
     */
    public List<Movie> getAllMovies() {
        return movieRepository.findAll();
    }

    /**
     * Lấy phim theo ID
     */
    public Optional<Movie> getMovieById(Integer id) {
        return movieRepository.findById(id);
    }

    /**
     * Tìm phim theo tên (không phân biệt hoa/thường)
     */
    public List<Movie> searchMoviesByTitle(String title) {
        return movieRepository.findByTitleContainingIgnoreCase(title);
    }

    /**
     * Lưu phim mới hoặc cập nhật phim
     */
    public Movie saveMovie(Movie movie) {
        LocalDateTime now = LocalDateTime.now();

        if (movie.getId() == null) {
            // Phim mới
            movie.setCreatedAt(now);
            movie.setUpdatedAt(now);
        } else {
            // Cập nhật phim cũ
            Optional<Movie> existingMovie = movieRepository.findById(movie.getId());
            if (existingMovie.isPresent()) {
                Movie existing = existingMovie.get();
                movie.setCreatedAt(existing.getCreatedAt());
                movie.setUpdatedAt(now);
            }
        }

        return movieRepository.save(movie);
    }

    /**
     * Xóa phim theo ID
     * Kiểm tra và xóa các showtimes liên quan trước khi xóa phim
     * Không cho phép xóa nếu đã có vé được đặt
     */
    @Transactional
    public void deleteMovie(Integer id) {
        if (!movieRepository.existsById(id)) {
            throw new RuntimeException("Phim không tồn tại!");
        }

        // Kiểm tra xem có vé nào đã được đặt cho phim này không
        Long ticketCount = ticketRepository.countByMovieId(id);
        if (ticketCount != null && ticketCount > 0) {
            throw new RuntimeException("Không thể xóa phim vì đã có " + ticketCount + " vé được đặt. Vui lòng hủy các đặt chỗ trước khi xóa phim.");
        }

        // Lấy tất cả showtimes liên quan đến phim này (kể cả inactive)
        List<Showtime> showtimes = showtimeRepository.findAllShowtimesByMovieId(id);
        
        // Xóa tất cả showtimes trước
        if (showtimes != null && !showtimes.isEmpty()) {
            for (Showtime showtime : showtimes) {
                showtimeRepository.delete(showtime);
            }
        }

        // Xóa tất cả MovieAvailableFormat liên quan
        List<MovieAvailableFormat> movieAvailableFormats = movieAvailableFormatRepository.findAllByMovieId(id);
        if (movieAvailableFormats != null && !movieAvailableFormats.isEmpty()) {
            for (MovieAvailableFormat maf : movieAvailableFormats) {
                movieAvailableFormatRepository.delete(maf);
            }
        }

        // Sau đó mới xóa phim
        movieRepository.deleteById(id);
    }

    /**
     * Kiểm tra phim có tồn tại không
     */
    public boolean movieExists(Integer id) {
        return movieRepository.existsById(id);
    }

    /**
     * Đếm tổng số phim
     */
    public long getTotalMovieCount() {
        return movieRepository.count();
    }
}
