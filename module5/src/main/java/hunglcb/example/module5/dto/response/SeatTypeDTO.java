package hunglcb.example.module5.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SeatTypeDTO {
    private Integer id;
    private String name;
    private BigDecimal surchargePrice;
}