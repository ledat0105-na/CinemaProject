package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.MovieAvailableFormat;
import hunglcb.example.module5.entity.MovieAvailableFormatId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovieAvailableFormatRepository extends JpaRepository<MovieAvailableFormat, MovieAvailableFormatId> {
    
    MovieAvailableFormat findById_MovieIdAndId_FormatId(Integer movieId, Integer formatId);

    /**
     * Tìm tất cả MovieAvailableFormat của một phim
     */
    @Query("SELECT maf FROM MovieAvailableFormat maf WHERE maf.id.movieId = :movieId")
    List<MovieAvailableFormat> findAllByMovieId(@Param("movieId") Integer movieId);
}

