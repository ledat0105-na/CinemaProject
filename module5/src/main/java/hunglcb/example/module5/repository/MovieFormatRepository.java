package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.MovieFormat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MovieFormatRepository extends JpaRepository<MovieFormat, Integer> {
}
