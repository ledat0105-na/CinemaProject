package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.PointHistory;
import hunglcb.example.module5.enums.PointTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface PointHistoryRepository extends JpaRepository<PointHistory, Integer> {

    Page<PointHistory> findByUser_IdOrderByCreatedAtDesc(Integer userId, Pageable pageable);

    Page<PointHistory> findByUser_IdAndTypeOrderByCreatedAtDesc(
            Integer userId, PointTransactionType type, Pageable pageable
    );

    Page<PointHistory> findByUser_IdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Integer userId, LocalDateTime from, LocalDateTime to, Pageable pageable
    );

    Page<PointHistory> findByUser_IdAndTypeAndCreatedAtBetweenOrderByCreatedAtDesc(
            Integer userId, PointTransactionType type, LocalDateTime from, LocalDateTime to, Pageable pageable
    );

    @Query("""
        select coalesce(sum(
            case
                when ph.type = hunglcb.example.module5.enums.PointTransactionType.EARN then ph.pointsAmount
                when ph.type = hunglcb.example.module5.enums.PointTransactionType.REDEEM then -ph.pointsAmount
                else 0
            end
        ), 0)
        from PointHistory ph
        where ph.user.id = :userId
    """)
    Integer getCurrentPoints(@Param("userId") Integer userId);

    @Query("""
       select abs(sum(p.pointsAmount))
       from PointHistory p
       where p.booking.id = :bookingId
         and p.type = 'REDEEM'
    """)
    Integer getRedeemedPoints(@Param("bookingId") Long bookingId);
}
