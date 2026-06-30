package hunglcb.example.module5.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyPromotionCodeDTO {
    private Integer id;
    private String codeValue;
    private String campaignName;
    private String discountDisplay;
    private String claimedAt;
    private Boolean isUsed;
    private String statusText;
    private LocalDateTime endDate;
    private Boolean isExpired;
    private Boolean isExpiringSoon; // Sắp hết hạn (còn 3 ngày)
}

