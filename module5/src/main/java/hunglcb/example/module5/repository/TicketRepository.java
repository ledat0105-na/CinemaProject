package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Integer> {
    @Query("SELECT t.seat.id FROM Ticket t " +
            "WHERE t.showtime.id = :showtimeId " +
            "AND t.booking.status = 'CONFIRMED'")
    List<Integer> findBookedSeatIdsByShowtimeId(@Param("showtimeId") Integer showtimeId);

    // Kiểm tra ghế đã được bán chưa (check cả PENDING và CONFIRMED)
    @Query("SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END " +
            "FROM Ticket t " +
            "WHERE t.showtime.id = :showtimeId " +
            "AND t.seat.id = :seatId " +
            "AND t.booking.status IN ('PENDING', 'CONFIRMED')")
    boolean isSeatBooked(@Param("showtimeId") Integer showtimeId,
                         @Param("seatId") Integer seatId);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.showtime.movieAvailableFormat.movie.id = :movieId")
    Long countByMovieId(@Param("movieId") Integer movieId);

    @Query("SELECT t FROM Ticket t WHERE t.showtime.movieAvailableFormat.movie.id = :movieId")
    List<Ticket> findByMovieId(@Param("movieId") Integer movieId);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.booking.user.id = :userId")
    Long countByUserId(@Param("userId") Integer userId);

    @Query("SELECT COALESCE(SUM(t.price), 0) FROM Ticket t WHERE t.showtime.movieAvailableFormat.movie.id = :movieId")
    BigDecimal sumRevenueByMovieId(@Param("movieId") Integer movieId);

    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.showtime.id = :showtimeId")
    Long countByShowtimeId(@Param("showtimeId") Integer showtimeId);

    @Query("SELECT t FROM Ticket t WHERE t.showtime.id = :showtimeId")
    List<Ticket> findByShowtimeId(@Param("showtimeId") Integer showtimeId);

    @Query("""
            SELECT t FROM Ticket t
                JOIN FETCH t.seat s
                LEFT JOIN FETCH s.seatType st
                JOIN FETCH t.showtime sh
                JOIN FETCH sh.movie m
                JOIN FETCH sh.room r
                LEFT JOIN FETCH r.cinema c
            WHERE t.booking.id = :bookingId
            """)
    List<Ticket> findByBookingIdWithRelations(Integer bookingId);

    List<Ticket> findByBookingId(Integer bookingId);

    // ✅ In toàn bộ vé (set scanned = true)
    @Modifying
    @Query("""
        update Ticket t
        set t.scanned = true
        where t.booking.id = :bookingId
          and (t.scanned = false or t.scanned is null)
    """)
    int markAllScannedByBooking(@Param("bookingId") Integer bookingId);

    @Query("""
    select count(t) > 0
    from Ticket t
    where t.booking.id = :bookingId
      and (t.scanned = false or t.scanned is null)
""")
    boolean existsUnscannedTicketByBooking(@Param("bookingId") Integer bookingId);

    // Filter theo tháng/năm - Count tickets by movie
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.showtime.movieAvailableFormat.movie.id = :movieId " +
            "AND YEAR(t.booking.bookingDate) = :year " +
            "AND MONTH(t.booking.bookingDate) = :month")
    Long countByMovieIdAndMonthYear(@Param("movieId") Integer movieId,
                                    @Param("year") int year,
                                    @Param("month") int month);

    // Filter theo tháng/năm - Sum revenue by movie
    @Query("SELECT COALESCE(SUM(t.price), 0) FROM Ticket t " +
            "WHERE t.showtime.movieAvailableFormat.movie.id = :movieId " +
            "AND YEAR(t.booking.bookingDate) = :year " +
            "AND MONTH(t.booking.bookingDate) = :month")
    BigDecimal sumRevenueByMovieIdAndMonthYear(@Param("movieId") Integer movieId,
                                               @Param("year") int year,
                                               @Param("month") int month);

    // Filter theo tháng/năm - Count tickets by user
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.booking.user.id = :userId " +
            "AND YEAR(t.booking.bookingDate) = :year " +
            "AND MONTH(t.booking.bookingDate) = :month")
    Long countByUserIdAndMonthYear(@Param("userId") Integer userId,
                                   @Param("year") int year,
                                   @Param("month") int month);

    // Filter theo tháng/năm - Count tickets by showtime
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.showtime.id = :showtimeId " +
            "AND YEAR(t.booking.bookingDate) = :year " +
            "AND MONTH(t.booking.bookingDate) = :month")
    Long countByShowtimeIdAndMonthYear(@Param("showtimeId") Integer showtimeId,
                                       @Param("year") int year,
                                       @Param("month") int month);

    // Filter theo năm - Count tickets by movie
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.showtime.movieAvailableFormat.movie.id = :movieId " +
            "AND YEAR(t.booking.bookingDate) = :year")
    Long countByMovieIdAndYear(@Param("movieId") Integer movieId,
                               @Param("year") int year);

    // Filter theo năm - Sum revenue by movie
    @Query("SELECT COALESCE(SUM(t.price), 0) FROM Ticket t " +
            "WHERE t.showtime.movieAvailableFormat.movie.id = :movieId " +
            "AND YEAR(t.booking.bookingDate) = :year")
    BigDecimal sumRevenueByMovieIdAndYear(@Param("movieId") Integer movieId,
                                          @Param("year") int year);

    // Filter theo năm - Count tickets by user
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.booking.user.id = :userId " +
            "AND YEAR(t.booking.bookingDate) = :year")
    Long countByUserIdAndYear(@Param("userId") Integer userId,
                              @Param("year") int year);

    // Filter theo năm - Count tickets by showtime
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.showtime.id = :showtimeId " +
            "AND YEAR(t.booking.bookingDate) = :year")
    Long countByShowtimeIdAndYear(@Param("showtimeId") Integer showtimeId,
                                  @Param("year") int year);

    // Filter theo ngày - Count tickets by movie
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.showtime.movieAvailableFormat.movie.id = :movieId " +
            "AND DATE(t.booking.bookingDate) = :date")
    Long countByMovieIdAndDate(@Param("movieId") Integer movieId,
                              @Param("date") java.time.LocalDate date);

    // Filter theo ngày - Sum revenue by movie
    @Query("SELECT COALESCE(SUM(t.price), 0) FROM Ticket t " +
            "WHERE t.showtime.movieAvailableFormat.movie.id = :movieId " +
            "AND DATE(t.booking.bookingDate) = :date")
    BigDecimal sumRevenueByMovieIdAndDate(@Param("movieId") Integer movieId,
                                          @Param("date") java.time.LocalDate date);

    // Filter theo ngày - Count tickets by user
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.booking.user.id = :userId " +
            "AND DATE(t.booking.bookingDate) = :date")
    Long countByUserIdAndDate(@Param("userId") Integer userId,
                             @Param("date") java.time.LocalDate date);

    // Filter theo ngày - Count tickets by showtime
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.showtime.id = :showtimeId " +
            "AND DATE(t.booking.bookingDate) = :date")
    Long countByShowtimeIdAndDate(@Param("showtimeId") Integer showtimeId,
                                  @Param("date") java.time.LocalDate date);

    // Filter theo khoảng ngày - Count tickets by movie
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.showtime.movieAvailableFormat.movie.id = :movieId " +
            "AND DATE(t.booking.bookingDate) >= :fromDate " +
            "AND DATE(t.booking.bookingDate) <= :toDate")
    Long countByMovieIdAndDateRange(@Param("movieId") Integer movieId,
                                    @Param("fromDate") java.time.LocalDate fromDate,
                                    @Param("toDate") java.time.LocalDate toDate);

    // Filter theo khoảng ngày - Sum revenue by movie
    @Query("SELECT COALESCE(SUM(t.price), 0) FROM Ticket t " +
            "WHERE t.showtime.movieAvailableFormat.movie.id = :movieId " +
            "AND DATE(t.booking.bookingDate) >= :fromDate " +
            "AND DATE(t.booking.bookingDate) <= :toDate")
    BigDecimal sumRevenueByMovieIdAndDateRange(@Param("movieId") Integer movieId,
                                               @Param("fromDate") java.time.LocalDate fromDate,
                                               @Param("toDate") java.time.LocalDate toDate);

    // Filter theo khoảng ngày - Count tickets by user
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.booking.user.id = :userId " +
            "AND DATE(t.booking.bookingDate) >= :fromDate " +
            "AND DATE(t.booking.bookingDate) <= :toDate")
    Long countByUserIdAndDateRange(@Param("userId") Integer userId,
                                   @Param("fromDate") java.time.LocalDate fromDate,
                                   @Param("toDate") java.time.LocalDate toDate);

    // Filter theo khoảng ngày - Count tickets by showtime
    @Query("SELECT COUNT(t) FROM Ticket t " +
            "WHERE t.showtime.id = :showtimeId " +
            "AND DATE(t.booking.bookingDate) >= :fromDate " +
            "AND DATE(t.booking.bookingDate) <= :toDate")
    Long countByShowtimeIdAndDateRange(@Param("showtimeId") Integer showtimeId,
                                      @Param("fromDate") java.time.LocalDate fromDate,
                                      @Param("toDate") java.time.LocalDate toDate);

}
