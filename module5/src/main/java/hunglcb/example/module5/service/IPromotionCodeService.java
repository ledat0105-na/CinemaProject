package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.PromotionCode;

import java.math.BigDecimal;


public interface IPromotionCodeService {
    PromotionCode checkCode(String code);
    double checkAndCalculate(String code, double total);
    public BigDecimal applyPromoForBooking(
            String promoCode,
            String membershipCode,
            BigDecimal total
    );
}
