package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.*;
import hunglcb.example.module5.enums.PromotionCodeStatus;
import hunglcb.example.module5.repository.BookingPromotionCodeRepository;
import hunglcb.example.module5.repository.BookingRepository;
import hunglcb.example.module5.repository.PromotionCodeRepository;
import hunglcb.example.module5.repository.PromotionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Slf4j
public class PromotionCodeService implements IPromotionCodeService {
    private final PromotionRepository promotionRepo;
    private final PromotionCodeRepository promotionCodeRepository;
    private final BookingPromotionCodeRepository bookingPromotionCodeRepository;
    private final BookingRepository bookingRepository;

    public PromotionCodeService(PromotionRepository promotionRepo, PromotionCodeRepository promotionCodeRepository, BookingPromotionCodeRepository bookingPromotionCodeRepository, BookingRepository bookingRepository) {
        this.promotionRepo = promotionRepo;
        this.promotionCodeRepository = promotionCodeRepository;
        this.bookingPromotionCodeRepository = bookingPromotionCodeRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public PromotionCode checkCode(String code) {

        Optional<PromotionCode> p = promotionRepo.findByCodeValue(code);

        if (p.isEmpty()) {
            return null;
        }

        PromotionCode promo = p.get();

        // chấp nhận code AVAILABLE hoặc CLAIMED (nhưng không chấp nhận USED hoặc LOCKED)
        if (promo.getStatus() != PromotionCodeStatus.AVAILABLE 
            && promo.getStatus() != PromotionCodeStatus.CLAIMED) {
            return null;
        }

        return promo;
    }
    
    // Overload method để kiểm tra mã với user context (kiểm tra ownership cho CLAIMED codes)
    public PromotionCode checkCode(String code, User user) {
        PromotionCode promo = checkCode(code);
        
        if (promo == null) {
            return null;
        }
        
        // Nếu mã là CLAIMED, kiểm tra xem user có phải là owner không
        if (promo.getStatus() == PromotionCodeStatus.CLAIMED) {
            if (user == null || promo.getUsedByUser() == null 
                || !promo.getUsedByUser().getId().equals(user.getId())) {
                return null; // Mã không thuộc về user này
            }
        }
        
        return promo;
    }

    @Override
    public double checkAndCalculate(String codeValue, double totalPrice) {

        PromotionCode promo = promotionCodeRepository.findByCodeValue(codeValue)
                .orElseThrow(() -> new RuntimeException("Mã giảm giá không tồn tại"));

        if (promo.getStatus() != PromotionCodeStatus.CLAIMED) {
            throw new RuntimeException("Mã giảm giá đã được sử dụng");
        }

        return applyDiscount(codeValue, totalPrice);
    }

    @Override
    public BigDecimal applyPromoForBooking(
            String promoCode,
            String membershipCode,
            BigDecimal total
    ) {

        if (promoCode == null || promoCode.isBlank()) {
            return total;
        }

        PromotionCode promo = promotionCodeRepository
                .findByCodeValue(promoCode.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException("Promo không tồn tại"));

        if (!promo.getStatus().equals(PromotionCodeStatus.CLAIMED)) {
            throw new IllegalArgumentException("Mã giảm giá đã được sử dụng hoặc không hợp lệ");
        }

        double discounted = applyDiscount(promoCode, total.doubleValue());

        return BigDecimal
                .valueOf(discounted)
                .max(BigDecimal.ZERO);
    }


    public double applyDiscount(String code, double totalPrice) {

        PromotionCode promotion = promotionRepo
                .findByCodeValue(code)
                .orElse(null);

        // Không có mã
        if (promotion == null) return totalPrice;

        // Kiểm tra trạng thái
        if (promotion.getStatus() != PromotionCodeStatus.CLAIMED) {
            return totalPrice;
        }

        // Lấy campaign chứa discount
        var camp = promotion.getCampaign();

        double price = totalPrice;

        // Giảm theo %
        if (camp.getDiscountPercentage() != null && camp.getDiscountPercentage() > 0) {
            price -= price * (camp.getDiscountPercentage() / 100.0);
        }

        // Giảm số tiền tuyệt đối
        if (camp.getDiscountAmount() != null
                && camp.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
            price -= camp.getDiscountAmount().doubleValue();
        }

        // Không cho giá âm
        if (price < 0) price = 0;

        return price;
    }

    public BigDecimal calculateDiscount(
            BigDecimal totalPrice,
            PromotionCampaign campaign
    ) {
        if (totalPrice == null || campaign == null) {
            return BigDecimal.ZERO;
        }

        // 1️⃣ Kiểm tra campaign active & thời gian
        LocalDateTime now = LocalDateTime.now();

        if (!Boolean.TRUE.equals(campaign.getActive())
                || now.isBefore(campaign.getStartDate())
                || now.isAfter(campaign.getEndDate())) {
            return BigDecimal.ZERO;
        }

        BigDecimal discount = BigDecimal.ZERO;

        // 2️⃣ Giảm theo %
        if (campaign.getDiscountPercentage() != null
                && campaign.getDiscountPercentage() > 0) {

            BigDecimal percentDiscount = totalPrice
                    .multiply(BigDecimal.valueOf(campaign.getDiscountPercentage()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            discount = discount.add(percentDiscount);
        }

        // 3️⃣ Giảm cố định
        if (campaign.getDiscountAmount() != null
                && campaign.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {

            discount = discount.add(campaign.getDiscountAmount());
        }

        // 4️⃣ Không cho giảm vượt quá tổng tiền
        if (discount.compareTo(totalPrice) > 0) {
            discount = totalPrice;
        }

        return discount;
    }

    @Transactional
    public PromotionCode validateUsable(String code, User user) {

        PromotionCode promotionCode = promotionCodeRepository
                .findByCodeValue(code)
                .orElseThrow(() ->
                        new IllegalArgumentException("Mã giảm giá không tồn tại"));

        // 1️⃣ Kiểm tra trạng thái
        if (promotionCode.getStatus() != PromotionCodeStatus.CLAIMED) {
            throw new IllegalArgumentException("Mã giảm giá đã được sử dụng hoặc bị khóa");
        }

        // 2️⃣ Kiểm tra user sở hữu mã
        if (promotionCode.getUsedByUser() != null
                && !promotionCode.getUsedByUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Mã giảm giá không thuộc về thành viên này");
        }

        return promotionCode;
    }

    @Transactional
    public void applyPromotionCode(
            Integer bookingId,
            String codeValue,
            Integer userId
    ) {

        // 1️⃣ Kiểm tra booking
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking không tồn tại"));

        // 2️⃣ Booking đã dùng mã chưa
        if (bookingPromotionCodeRepository.existsByBooking_Id(bookingId)) {
            throw new RuntimeException("Booking đã áp dụng mã giảm giá");
        }

        // 3️⃣ Kiểm tra mã có thuộc user không
        PromotionCode promotionCode =
                promotionCodeRepository
                        .findByCodeValueAndUsedByUser_Id(codeValue, userId)
                        .orElseThrow(() ->
                                new RuntimeException("Mã không thuộc về user"));

        // 4️⃣ Kiểm tra trạng thái
        if (promotionCode.getStatus() != PromotionCodeStatus.AVAILABLE) {
            throw new RuntimeException("Mã giảm giá không khả dụng");
        }

        // 5️⃣ Tính tiền giảm
        BigDecimal discountAmount = calculateDiscount(
                booking.getTotalPrice(),
                promotionCode.getCampaign()
        );

        // 6️⃣ Lưu booking_promotion_codes
        BookingPromotionCode bpc = BookingPromotionCode.builder()
                .id(new BookingPromotionCodeId(
                        bookingId,
                        promotionCode.getId()
                ))
                .booking(booking)
                .promotionCode(promotionCode)
                .discountAmount(discountAmount)
                .build();

        bookingPromotionCodeRepository.save(bpc);

        // 7️⃣ Update promotion_codes
        promotionCode.setStatus(PromotionCodeStatus.USED);
        promotionCode.setUsedAt(LocalDateTime.now());
        promotionCode.setUsedByUser(
                promotionCode.getUsedByUser() // hoặc set lại user nếu cần
        );

        promotionCodeRepository.save(promotionCode);
    }

    @Transactional
    public void processPromoCodeForBooking(
            Booking booking,
            String promoCode,
            BigDecimal originalTotal
    ) {
        if (promoCode == null || promoCode.isBlank()) {
            log.debug("No promo code to process for booking {}", booking.getId());
            return;
        }

        if (booking.getUser() == null) {
            log.warn("Cannot apply promo code without user for booking {}", booking.getId());
            return;
        }

        // Tìm promo code
        PromotionCode promotionCodeEntity = promotionCodeRepository
                .findByCodeValue(promoCode)
                .orElse(null);

        if (promotionCodeEntity == null) {
            log.warn("Promo code {} not found", promoCode);
            return;
        }

        // Kiểm tra đã được dùng chưa
        if (promotionCodeEntity.getStatus() == PromotionCodeStatus.USED) {
            log.warn("Promo code {} already used", promoCode);
            return;
        }

        // Tính discount amount
        BigDecimal discountAmount = originalTotal.subtract(booking.getTotalPrice());
        if (discountAmount.compareTo(BigDecimal.ZERO) < 0) {
            discountAmount = BigDecimal.ZERO;
        }

        BookingPromotionCodeId compositeId = new BookingPromotionCodeId(
                booking.getId(),
                promotionCodeEntity.getId()
        );

        // ✅ LƯU BOOKING_PROMOTION_CODE (ĐÚNG CẤU TRÚC BẢNG)
        BookingPromotionCode bookingPromoCode = BookingPromotionCode.builder()
                .id(compositeId)              // ⬅️ Set composite key
                .booking(booking)             // ⬅️ Set booking entity
                .promotionCode(promotionCodeEntity)  // ⬅️ Set promotion code entity
                .discountAmount(discountAmount)
                .build();


        bookingPromotionCodeRepository.save(bookingPromoCode);

        // Set promo status = USED
        promotionCodeEntity.setStatus(PromotionCodeStatus.USED);
        promotionCodeEntity.setUsedByUser(booking.getUser());
        promotionCodeEntity.setUsedAt(LocalDateTime.now());
        promotionCodeRepository.save(promotionCodeEntity);

        log.info("✅ Promo code {} applied to booking {} with discount {}",
                promoCode, booking.getId(), discountAmount);
    }
}

