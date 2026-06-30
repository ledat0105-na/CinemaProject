package hunglcb.example.module5.dto.response;

import hunglcb.example.module5.enums.PointTransactionType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PointHistoryResponse {
    private Integer pointsAmount;
    private PointTransactionType type;
    private String description;
    private LocalDateTime createdAt;
}
