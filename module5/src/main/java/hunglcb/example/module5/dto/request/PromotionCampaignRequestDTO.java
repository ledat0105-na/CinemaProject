package hunglcb.example.module5.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PromotionCampaignRequestDTO {

    private Integer id;

    @NotBlank(message = "Tiêu đề không được để trống")
    @Size(max = 100, message = "Tiêu đề không quá 100 ký tự")
    private String name;

    @NotNull(message = "Thời gian bắt đầu không được để trống")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime startDate;

    @NotNull(message = "Thời gian kết thúc không được để trống")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime endDate;

    @Size(max = 255, message = "Chi tiết không quá 255 ký tự")
    private String description;

    // Mức giảm giá - có thể là phần trăm hoặc số tiền
    private Integer discountPercentage;

    @DecimalMin(value = "0.0", message = "Mức giảm giá phải >= 0")
    private BigDecimal discountAmount;

    @Min(value = 0, message = "Số lượng mã phải >= 0")
    private Integer totalQuantity;

    // Mẫu prefix cho mã code tự động (e.g., "KHUYENMAI-")
    private String codePrefix;

    // Ảnh khuyến mãi
    private String imageUrl; // Đường dẫn ảnh đã lưu
    private MultipartFile imageFile; // File upload từ form

    @Builder.Default
    private Boolean active = true;

    // Validation: Phải có ít nhất một loại giảm giá
    @AssertTrue(message = "Phải có mức giảm giá (phần trăm hoặc số tiền)")
    public boolean isValidDiscount() {
        return (discountPercentage != null && discountPercentage > 0)
                || (discountAmount != null && discountAmount.compareTo(BigDecimal.ZERO) > 0);
    }

    // Validation: Thời gian kết thúc phải sau thời gian bắt đầu
    @AssertTrue(message = "Thời gian kết thúc phải sau thời gian bắt đầu")
    public boolean isValidDateRange() {
        if (startDate == null || endDate == null) {
            return true; // Để @NotNull xử lý
        }
        return endDate.isAfter(startDate);
    }
}
