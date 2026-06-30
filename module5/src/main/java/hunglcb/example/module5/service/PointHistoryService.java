package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.response.PointHistoryPageResponse;
import hunglcb.example.module5.dto.response.PointHistoryResponse;
import hunglcb.example.module5.entity.PointHistory;
import hunglcb.example.module5.enums.PointTransactionType;
import hunglcb.example.module5.repository.PointHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class PointHistoryService {

    private final PointHistoryRepository pointHistoryRepository;

    public PointHistoryPageResponse getPointHistoryPage(
            Integer userId,
            PointTransactionType type,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size
    ) {
        Integer currentPoints = pointHistoryRepository.getCurrentPoints(userId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        boolean hasType = type != null;
        boolean hasDate = fromDate != null || toDate != null;

        LocalDateTime from = null;
        LocalDateTime to = null;

        if (hasDate) {
            LocalDate fromD = (fromDate != null) ? fromDate : LocalDate.of(1970, 1, 1);
            LocalDate toD = (toDate != null) ? toDate : LocalDate.now();
            from = fromD.atStartOfDay();
            to = toD.atTime(LocalTime.MAX);
        }

        Page<PointHistory> pageEntity;
        if (hasType && hasDate) {
            pageEntity = pointHistoryRepository
                    .findByUser_IdAndTypeAndCreatedAtBetweenOrderByCreatedAtDesc(userId, type, from, to, pageable);
        } else if (hasType) {
            pageEntity = pointHistoryRepository
                    .findByUser_IdAndTypeOrderByCreatedAtDesc(userId, type, pageable);
        } else if (hasDate) {
            pageEntity = pointHistoryRepository
                    .findByUser_IdAndCreatedAtBetweenOrderByCreatedAtDesc(userId, from, to, pageable);
        } else {
            pageEntity = pointHistoryRepository
                    .findByUser_IdOrderByCreatedAtDesc(userId, pageable);
        }

        Page<PointHistoryResponse> histories = pageEntity.map(this::toResponse);
        return new PointHistoryPageResponse(currentPoints, histories);
    }

    private PointHistoryResponse toResponse(PointHistory p) {
        return new PointHistoryResponse(
                p.getPointsAmount(),
                p.getType(),
                p.getDescription(),
                p.getCreatedAt()
        );
    }
}
