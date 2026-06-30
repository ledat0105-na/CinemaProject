package hunglcb.example.module5.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.data.domain.Page;

@Getter
@AllArgsConstructor
public class PointHistoryPageResponse {
    private Integer currentPoints;
    private Page<PointHistoryResponse> histories;
}
