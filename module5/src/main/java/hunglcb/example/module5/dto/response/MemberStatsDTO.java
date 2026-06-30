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
public class MemberStatsDTO {
    private String membershipCode; // Mã thành viên
    private String name; // Tên thành viên
    private String email;
    private Long ticketCount; // Số lượng vé
    private BigDecimal totalRevenue; // Tổng tiền
    private Integer loyaltyPoints; // Điểm tích lũy
    private LocalDateTime registrationDate;
    private Boolean active;
    private Double percentage; // Phần trăm so với thành viên hàng đầu
}

