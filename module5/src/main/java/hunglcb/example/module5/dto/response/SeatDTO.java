package hunglcb.example.module5.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class SeatDTO {
    private Integer id;
    private String seatCode;
    private String rowName;
    private Integer seatNumber;
    private String seatTypeName;
    private BigDecimal seatPrice;
    private String status;
}
