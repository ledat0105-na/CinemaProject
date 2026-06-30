package hunglcb.example.module5.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SePayCreateRequest {
    private String accountNumber;
    private Integer amount;
    private String content;
    private String bankCode;
}

