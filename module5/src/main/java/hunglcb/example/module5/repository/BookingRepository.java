package hunglcb.example.module5.repository;

import hunglcb.example.module5.dto.request.TicketHistoryRequest;
import hunglcb.example.module5.dto.response.BookingDetailDTO;
import hunglcb.example.module5.dto.response.TicketHistoryResponse;
import hunglcb.example.module5.entity.Booking;
import hunglcb.example.module5.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Integer> {
    List<Booking> findByStaffIdOrderByBookingDateDesc(Integer staffId);

    // Thống kê theo ngày
    @Query("SELECT COUNT(b) FROM Booking b " +
            "WHERE b.staff.id = :staffId " +
            "AND DATE(b.bookingDate) = :date")
    long countByStaffAndDate(@Param("staffId") Integer staffId,
                             @Param("date") LocalDate date);

    List<Booking> findByUserId(Integer userId);

    // Filter bookings by user and month/year
    @Query("SELECT b FROM Booking b " +
            "WHERE b.user.id = :userId " +
            "AND YEAR(b.bookingDate) = :year " +
            "AND MONTH(b.bookingDate) = :month " +
            "AND b.status = 'CONFIRMED'")
    List<Booking> findByUserIdAndMonthYear(@Param("userId") Integer userId,
                                           @Param("year") int year,
                                           @Param("month") int month);

    // Filter bookings by user and year
    @Query("SELECT b FROM Booking b " +
            "WHERE b.user.id = :userId " +
            "AND YEAR(b.bookingDate) = :year " +
            "AND b.status = 'CONFIRMED'")
    List<Booking> findByUserIdAndYear(@Param("userId") Integer userId,
                                      @Param("year") int year);

    // Filter bookings by user and date
    @Query("SELECT b FROM Booking b " +
            "WHERE b.user.id = :userId " +
            "AND DATE(b.bookingDate) = :date " +
            "AND b.status = 'CONFIRMED'")
    List<Booking> findByUserIdAndDate(@Param("userId") Integer userId,
                                      @Param("date") LocalDate date);

    // Filter bookings by user and date range
    @Query("SELECT b FROM Booking b " +
            "WHERE b.user.id = :userId " +
            "AND DATE(b.bookingDate) >= :fromDate " +
            "AND DATE(b.bookingDate) <= :toDate " +
            "AND b.status = 'CONFIRMED'")
    List<Booking> findByUserIdAndDateRange(@Param("userId") Integer userId,
                                           @Param("fromDate") LocalDate fromDate,
                                           @Param("toDate") LocalDate toDate);

    List<Booking> findByStatus(BookingStatus status);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.user.id = :userId")
    Long countByUserId(@Param("userId") Integer userId);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.bookingDate >= :startDate AND b.bookingDate < :endDate")
    Long countByBookingDateBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.user.createdAt >= :startDate AND b.user.createdAt < :endDate")
    Long countNewMembersBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("""
    SELECT new hunglcb.example.module5.dto.response.BookingDetailDTO(
        b.id,
        u.membershipCode,
        COALESCE(b.customerName, u.fullName),
        COALESCE(b.customerPhone, u.phone),
        m.title,
        s.startTime,
        s.endTime,
        CASE
            WHEN COUNT(t) = SUM(CASE WHEN t.scanned = true THEN 1 ELSE 0 END)
            THEN true
            ELSE false
        END
    )
    FROM Booking b
    LEFT JOIN b.user u
    JOIN b.tickets t
    JOIN t.showtime s
    JOIN s.movie m
    WHERE (
        :keyword IS NULL
        OR CAST(b.id AS string) LIKE CONCAT('%', :keyword, '%')
        OR u.membershipCode LIKE CONCAT('%', :keyword, '%')
        OR b.customerName LIKE CONCAT('%', :keyword, '%')
        OR b.customerPhone LIKE CONCAT('%', :keyword, '%')
        OR m.title LIKE CONCAT('%', :keyword, '%')
    )
    GROUP BY
        b.id,
        u.membershipCode,
        b.customerName,
        u.fullName,
        b.customerPhone,
        u.phone,
        m.title,
        s.startTime,
        s.endTime
    ORDER BY b.id DESC
""")
    Page<BookingDetailDTO> searchBookings(
            @Param("keyword") String keyword,
            Pageable pageable
    );



    @Query("""
    SELECT new hunglcb.example.module5.dto.response.BookingDetailDTO(
        b.id,
        u.membershipCode,
        COALESCE(b.customerName, u.fullName),
        COALESCE(b.customerPhone, u.phone),
        m.title,
        s.startTime,
        s.endTime,
        CASE
            WHEN COUNT(t) = SUM(CASE WHEN t.scanned = true THEN 1 ELSE 0 END)
            THEN true
            ELSE false
        END
    )
    FROM Booking b
    LEFT JOIN b.user u
    JOIN b.tickets t
    JOIN t.showtime s
    JOIN s.movie m
    GROUP BY
        b.id,
        u.membershipCode,
        b.customerName,
        u.fullName,
        b.customerPhone,
        u.phone,
        m.title,
        s.startTime,
        s.endTime
        ORDER BY b.id DESC
""")
    Page<BookingDetailDTO> findAllBookings(Pageable pageable);
    Page<Booking> findByUserId(Pageable pageable,Integer userId);

    @Query("""
    SELECT DISTINCT new hunglcb.example.module5.dto.response.TicketHistoryResponse(
        m.title,
        s.startTime,
        b.totalPrice,
        b.status
    )
    FROM Booking b
    JOIN b.tickets t
    JOIN t.showtime s
    JOIN s.movie m
    WHERE b.user.id = :userId
    ORDER BY s.startTime DESC
    """)
    List<TicketHistoryResponse> findAllTicketHistory(@Param("userId") Integer userId);


    @Query("""
    SELECT DISTINCT new hunglcb.example.module5.dto.response.TicketHistoryResponse(
        m.title,
        s.startTime,
        b.totalPrice,
        b.status
    )
    FROM Booking b
    JOIN b.tickets t
    JOIN t.showtime s
    JOIN s.movie m
    WHERE b.user.id = :userId
        AND LOWER(m.title) LIKE LOWER(CONCAT('%', :q, '%'))
    ORDER BY s.startTime DESC
    """)
    List<TicketHistoryResponse> searchTicketHistory(
            @Param("userId") Integer userId,
            @Param("q") String q
    );

    Page<Booking> findByUserId(Integer userId, Pageable pageable);
}
