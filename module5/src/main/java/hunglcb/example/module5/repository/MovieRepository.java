package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.Movie;
import hunglcb.example.module5.enums.MovieStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Integer> {
    @Query("SELECT DISTINCT m FROM Movie m " +
            "LEFT JOIN FETCH m.showtimes s " +
            "WHERE m.status = 'NOW_SHOWING' " +
            "AND s.startTime >= :startOfDay AND s.startTime < :endOfDay " +
            "AND s.startTime > CURRENT_TIMESTAMP " + // Chỉ lấy suất chiếu chưa bắt đầu
            "ORDER BY m.title, s.startTime")
    List<Movie> findNowShowingMoviesWithFilteredShowtimes(
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay
    );

    List<Movie> findByStatus(MovieStatus status);
}


