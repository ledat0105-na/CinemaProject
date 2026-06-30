package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.DayType;
import hunglcb.example.module5.repository.DayTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.MonthDay;

@Service
@RequiredArgsConstructor
public class DayTypeService {

    private final DayTypeRepository dayTypeRepository;

    // Giá gốc cố định (có thể dời ra application.yml sau)
    private static final BigDecimal BASE_PRICE = BigDecimal.valueOf(45_000);

    // ID đúng theo DB hiện tại của bạn
    private static final int DAY_TYPE_WEEKDAY = 1;
    private static final int DAY_TYPE_WEEKEND = 2;
    private static final int DAY_TYPE_HOLIDAY = 3;
    private static final int SEAT_TYPE_VIP = 4;

    // Ngày lễ cố định (dương lịch)
    private static final MonthDay[] HOLIDAYS = {
            MonthDay.of(1, 1),   // Tết Dương lịch
            MonthDay.of(4, 30),  // 30/4
            MonthDay.of(5, 1),   // 1/5
            MonthDay.of(9, 2)    // 2/9
            // Tết Âm lịch: bạn có thể thêm thủ công vào DB khi gần Tết
    };

    // ====================== TÍNH GIÁ VÉ CHÍNH ======================
    public BigDecimal calculatePrice(LocalDate showDate, boolean isVipSeat) {
        BigDecimal price = BASE_PRICE;

        // 1. Phụ thu theo ngày
        DayType dayType = determineDayType(showDate);
        price = price.add(dayType.getSurchargePrice());

        // 2. Phụ thu ghế VIP
        if (isVipSeat) {
            DayType vipType = dayTypeRepository.findById(SEAT_TYPE_VIP)
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy phụ thu Ghế VIP"));
            price = price.add(vipType.getSurchargePrice());
        }

        return price;
    }

    // Xác định loại ngày
    private DayType determineDayType(LocalDate date) {
        // Ưu tiên ngày lễ
        if (isHoliday(date)) {
            return dayTypeRepository.findById(DAY_TYPE_HOLIDAY)
                    .orElse(fallbackWeekday());
        }
        // Tiếp theo là cuối tuần
        if (isWeekend(date)) {
            return dayTypeRepository.findById(DAY_TYPE_WEEKEND)
                    .orElse(fallbackWeekday());
        }
        // Mặc định ngày thường
        return fallbackWeekday();
    }

    private DayType fallbackWeekday() {
        return dayTypeRepository.findById(DAY_TYPE_WEEKDAY)
                .orElse(DayType.builder().surchargePrice(BigDecimal.ZERO).build());
    }

    private boolean isWeekend(LocalDate date) {
        int day = date.getDayOfWeek().getValue();
        return day == 6 || day == 7; // Thứ 6 = 6, CN = 7
    }

    private boolean isHoliday(LocalDate date) {
        MonthDay md = MonthDay.from(date);
        for (MonthDay holiday : HOLIDAYS) {
            if (md.equals(holiday)) return true;
        }
        return false;
    }

    // ====================== CHO TRANG BẢNG GIÁ VÉ ======================
    public BigDecimal getWeekdayPrice() {
        DayType dt = fallbackWeekday();
        return BASE_PRICE.add(dt.getSurchargePrice()); // 45.000đ
    }

    public BigDecimal getWeekendPrice() {
        DayType dt = dayTypeRepository.findById(DAY_TYPE_WEEKEND)
                .orElse(fallbackWeekday());
        return BASE_PRICE.add(dt.getSurchargePrice()); // 45.000 + 30.000 = 75.000đ
    }

    public BigDecimal getHolidayPrice() {
        DayType dt = dayTypeRepository.findById(DAY_TYPE_HOLIDAY)
                .orElse(fallbackWeekday());
        return BASE_PRICE.add(dt.getSurchargePrice()); // 45.000 + 30.000 = 75.000đ
    }

    public BigDecimal getVipSurcharge() {
        return dayTypeRepository.findById(SEAT_TYPE_VIP)
                .map(DayType::getSurchargePrice)
                .orElse(BigDecimal.valueOf(50_000));
    }
}