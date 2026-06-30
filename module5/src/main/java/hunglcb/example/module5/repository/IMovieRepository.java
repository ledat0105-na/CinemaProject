package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IMovieRepository extends JpaRepository<Movie, Integer> {
    List<Movie> findByTitleContainingIgnoreCase(String title);
}
