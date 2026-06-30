package hunglcb.example.module5.repository;

import hunglcb.example.module5.dto.response.SeatDTO;
import hunglcb.example.module5.entity.Room;
import hunglcb.example.module5.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Integer> {
    @Query("SELECT s FROM Seat s WHERE s.room.id = :roomId AND s.active = true " +
            "ORDER BY s.rowName ASC, s.seatNumber ASC")
    List<Seat> findActiveSeatsOrderedByRoomId(@Param("roomId") Integer roomId);
   @Query("""
        SELECT new hunglcb.example.module5.dto.response.SeatDTO(
            s.id,
            CONCAT(s.rowName, s.seatNumber),
            s.rowName,
            s.seatNumber,
            st.name,
            t.price,
            'booked'
        )
        FROM Ticket t
        JOIN t.seat s
        JOIN s.seatType st
        WHERE t.booking.id = :bookingId
    """)
    List<SeatDTO> findSeatsByBookingId(@Param("bookingId") Integer bookingId);

    @Query("""
    select s.id
    from Seat s
    where s.room.id = (
        select st.room.id
        from Showtime st
        where st.id = :showtimeId
    )
    and concat(s.rowName, s.seatNumber) in :seatCodes
""")
    List<Integer> findSeatIdsByShowtimeAndCodes(
            @Param("showtimeId") Integer showtimeId,
            @Param("seatCodes") List<String> seatCodes
    );
    List<Seat> findByRoomId(Integer roomId);
    List<Seat> findByRoomIdOrderByRowNameAscSeatNumberAsc(Integer roomId);
    Long countByRoomIdAndActiveTrue(Integer id);
    boolean existsByRoomAndRowNameAndSeatNumber(Room room, String rowName, Integer seatNumber);
}
