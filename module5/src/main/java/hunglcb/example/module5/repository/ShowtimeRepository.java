package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.Showtime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ShowtimeRepository extends JpaRepository<Showtime, Integer> {
    @Query("SELECT s FROM Showtime s " +
            "LEFT JOIN FETCH s.room " +
            "LEFT JOIN FETCH s.movieAvailableFormat maf " +
            "LEFT JOIN FETCH maf.movie " +
            "LEFT JOIN FETCH maf.format " +
            "WHERE s.id = :id")
    Optional<Showtime> findByIdWithDetails(@Param("id") Integer id);

    @Query("select distinct date(s.startTime) from Showtime s order by date(s.startTime)")
    List<Date> findDistinctShowDates();

    @Query(value = "SELECT DISTINCT CAST(DATE(s.start_time) AS CHAR) as show_date " +
           "FROM showtimes s " +
           "JOIN rooms r ON s.room_id = r.id " +
           "WHERE s.movie_id = :movieId " +
           "AND r.cinema_id = :cinemaId " +
           "AND s.start_time >= CURRENT_TIMESTAMP " +
           "AND s.start_time < DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 3 DAY) " +
           "AND (s.is_active = true OR s.is_active IS NULL) " +
           "ORDER BY show_date",
           nativeQuery = true)
    List<String> findShowDatesByMovieAndCinema(@Param("movieId") Integer movieId,
                                               @Param("cinemaId") Integer cinemaId);

    @Query(value = "SELECT s.* FROM showtimes s " +
           "JOIN rooms r ON s.room_id = r.id " +
           "WHERE s.movie_id = :movieId " +
           "AND r.cinema_id = :cinemaId " +
           "AND DATE(s.start_time) = :showDate " +
           "AND s.start_time >= CURRENT_TIMESTAMP " +
           "AND s.start_time < DATE_ADD(CURRENT_TIMESTAMP, INTERVAL 3 DAY) " +
           "AND (s.is_active = true OR s.is_active IS NULL) " +
           "ORDER BY s.start_time",
           nativeQuery = true)
    List<Showtime> findShowtimesByMovieCinemaAndDate(@Param("movieId") Integer movieId,
                                                      @Param("cinemaId") Integer cinemaId,
                                                      @Param("showDate") Date showDate);

    @Query(value = "SELECT s.* FROM showtimes s " +
           "JOIN rooms r ON s.room_id = r.id " +
           "WHERE s.movie_id = :movieId " +
           "AND (s.is_active = true OR s.is_active IS NULL) " +
           "ORDER BY r.cinema_id, s.start_time",
           nativeQuery = true)
    List<Showtime> findShowtimesByMovieId(@Param("movieId") Integer movieId);

    /**
     * Tìm tất cả showtimes của một phim (kể cả inactive) - dùng để xóa phim
     */
    @Query(value = "SELECT s.* FROM showtimes s " +
           "WHERE s.movie_id = :movieId",
           nativeQuery = true)
    List<Showtime> findAllShowtimesByMovieId(@Param("movieId") Integer movieId);
    @Query(value = "SELECT DISTINCT DATE(start_time) " +
            "FROM showtimes " +
            "WHERE start_time BETWEEN :start AND :end " +
            "AND is_active = true " +
            "ORDER BY DATE(start_time)",
            nativeQuery = true)
    List<LocalDate> findDistinctShowtimeDates(
            @Param("start") LocalDateTime start,
            @Param("end")   LocalDateTime end
    );

    // Cách này vẫn giữ nguyên (JPQL bình thường)
    @Query("SELECT s FROM Showtime s " +
            "JOIN FETCH s.movieAvailableFormat maf " +
            "JOIN FETCH maf.movie " +
            "JOIN FETCH maf.format " +
            "JOIN FETCH s.room r " +
            "JOIN FETCH r.cinema " +
            "WHERE s.startTime BETWEEN :start AND :end " +
            "AND s.active = true " +
            "ORDER BY s.startTime")
    List<Showtime> findByStartTimeBetweenAndActiveTrue(
            @Param("start") LocalDateTime start,
            @Param("end")   LocalDateTime end
    );
    /**
     * Xóa showtime bằng native query để đảm bảo xóa thật trong database
     */
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query(value = "DELETE FROM showtimes WHERE id = :id", nativeQuery = true)
    void deleteShowtimeById(@Param("id") Integer id);

    /**
     * Tìm tất cả showtimes trong cùng phòng và có thời gian overlap hoặc quá gần với showtime mới
     * @param roomId ID của phòng chiếu
     * @param startTime Thời gian bắt đầu của showtime mới
     * @param endTime Thời gian kết thúc của showtime mới
     * @return Danh sách showtimes có conflict
     */
    @Query("SELECT s FROM Showtime s " +
            "WHERE s.room.id = :roomId " +
            "AND (s.active = true OR s.active IS NULL) " +
            "AND ((s.startTime < :endTime AND s.endTime > :startTime) " +
            "     OR (s.startTime >= :startTime AND s.startTime < :endTime) " +
            "     OR (s.endTime > :startTime AND s.endTime <= :endTime)) " +
            "ORDER BY s.startTime")
    List<Showtime> findConflictingShowtimes(
            @Param("roomId") Integer roomId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    /**
     * Tìm tất cả showtimes trong cùng phòng trong ngày để kiểm tra khoảng cách
     * @param roomId ID của phòng chiếu
     * @param date Ngày cần kiểm tra
     * @return Danh sách showtimes trong ngày
     */
    @Query("SELECT s FROM Showtime s " +
            "LEFT JOIN FETCH s.room " +
            "LEFT JOIN FETCH s.movieAvailableFormat maf " +
            "LEFT JOIN FETCH maf.movie " +
            "LEFT JOIN FETCH maf.format " +
            "WHERE s.room.id = :roomId " +
            "AND DATE(s.startTime) = :date " +
            "AND (s.active = true OR s.active IS NULL) " +
            "ORDER BY s.startTime")
    List<Showtime> findShowtimesByRoomAndDate(
            @Param("roomId") Integer roomId,
            @Param("date") LocalDate date
    );

}



