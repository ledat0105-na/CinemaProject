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
public class PromotionListDTO {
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
    private String dateRangeDisplay;
    private Long availableCodesCount;
    private Long claimedCodesCount;
    private String codeStatusText;
    private Boolean isOutOfStock;
    private String imageUrl;
    private String campaignStatus; // "UPCOMING", "ONGOING", "ENDED"
}
