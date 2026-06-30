package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.Room;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Integer> {
    List<Room> findByCinemaIdAndActiveTrue(Integer cinemaId);
    List<Room> findAllByActiveTrue();
    List<Room> findAllByOrderByIdAsc();
    Page<Room> findByCinemaId(Integer cinemaId, Pageable pageable);
    @Query("SELECT r FROM Room r WHERE r.cinema.id = :cinemaId AND LOWER(r.name) = LOWER(:name) AND (:id IS NULL OR r.id != :id)")
    Optional<Room> findByCinemaIdAndNameIgnoreCase(Long cinemaId, String name, Integer id);


}
