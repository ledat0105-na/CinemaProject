package hunglcb.example.module5.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromotionDetailDTO {
    private Integer id;
    private String name;
    private String description;
    private Integer discountPercentage;
    private BigDecimal discountAmount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Integer totalQuantity;
    private Boolean isActive;
    private String discountDisplay;
    private String startDateDisplay;
    private String endDateDisplay;
    private String dateRangeDisplay;
    private Boolean isCurrentlyActive;
    private String statusText;
    private Long availableCodesCount;
    private String codeStatusText;
    private Boolean isOutOfStock;
    private String imageUrl;
}

