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
public class DayTypeDTO {
    private Integer id;
    private String name;
    private String description;
    private BigDecimal surchargePrice;
}
