package hunglcb.example.module5.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovieStatsDTO {
    private String name;
    private Integer releaseYear;
    private Long ticketCount; // Số lượng vé bán được
    private BigDecimal totalRevenue; // Tổng tiền (doanh thu)
    private List<GenreDTO> genres;
    private Double percentage; // Phần trăm so với phim hàng đầu
}

