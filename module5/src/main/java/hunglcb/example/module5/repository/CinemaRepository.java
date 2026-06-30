package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.Cinema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CinemaRepository extends JpaRepository<Cinema, Integer> {

    @Query(value = "SELECT DISTINCT c.* FROM cinemas c " +
           "JOIN rooms r ON r.cinema_id = c.id " +
           "JOIN showtimes s ON s.room_id = r.id " +
           "WHERE s.movie_id = :movieId " +
           "AND (c.is_active = true OR c.is_active IS NULL) " +
           "AND (s.is_active = true OR s.is_active IS NULL)",
           nativeQuery = true)
    List<Cinema> findCinemasByMovieId(@Param("movieId") Integer movieId);
}


