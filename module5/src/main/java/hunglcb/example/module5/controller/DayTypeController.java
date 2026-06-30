package hunglcb.example.module5.controller;

import hunglcb.example.module5.service.DayTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class DayTypeController {

    private final DayTypeService dayTypeService;

    @GetMapping("/prices")
    public String ticketPrices(Model model) {
        model.addAttribute("weekdayPrice", dayTypeService.getWeekdayPrice());
        model.addAttribute("weekendPrice", dayTypeService.getWeekendPrice());
        model.addAttribute("holidayPrice", dayTypeService.getHolidayPrice());
        model.addAttribute( "vipSurcharge", dayTypeService.getVipSurcharge());
        return "bang-gia-ve";
    }
}
