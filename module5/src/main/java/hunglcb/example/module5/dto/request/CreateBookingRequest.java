package hunglcb.example.module5.dto.request;

import hunglcb.example.module5.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateBookingRequest {
    private Integer showtimeId;
    private List<Integer> seatIds;

    // chỉ dùng để tra user
    private String membershipCode;

    // dùng cho khách lẻ
    private String customerName;
    private String customerEmail;
    private String customerPhone;

    private String promoCode;

    private BigDecimal totalPrice;

    private PaymentMethod paymentMethod; // CASH | PAYOS | POINT | VNPAY
}
