package hunglcb.example.module5.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenreStatsDTO {
    private String name;
    private Long movieCount;
    private Long totalViews;
    private Double averageViews;
    private Double percentage;
}






