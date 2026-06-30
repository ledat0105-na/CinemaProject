package hunglcb.example.module5.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SePayWebhookRequest {
    
    @JsonProperty("id")
    private Long id;
    
    @JsonProperty("gateway")
    private String gateway;
    
    @JsonProperty("transactionDate")
    private String transactionDate;
    
    @JsonProperty("accountNumber")
    private String accountNumber;
    
    @JsonProperty("sub_account")
    private String subAccount;
    
    @JsonProperty("amount_in")
    private Integer amountIn;
    
    @JsonProperty("amount_out")
    private Integer amountOut;
    
    @JsonProperty("accumulated")
    private Integer accumulated;
    
    @JsonProperty("code")
    private String code;
    
    @JsonProperty("content")
    private String transactionContent;
    
    @JsonProperty("transferType")
    private String transferType;
    
    @JsonProperty("description")
    private String description;
    
    @JsonProperty("transferAmount")
    private Integer transferAmount;
    
    @JsonProperty("referenceCode")
    private String referenceCode;
    
    @JsonProperty("reference_number")
    private String referenceNumber;
    
    @JsonProperty("body")
    private String body;
    
    @JsonProperty("bank_brand_name")
    private String bankBrandName;
}

