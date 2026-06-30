package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.request.MovieShowtimeDTO;
import hunglcb.example.module5.service.ShowtimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping
@RequiredArgsConstructor
public class ScheduleController {
    @Autowired
    private ShowtimeService showtimeService;
    @GetMapping("/schedule")
    public String lichChieu(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {

        LocalDate selectedDate = (date != null) ? date : LocalDate.now();

        List<LocalDate> dateList = showtimeService.getAvailableDates();

        List<MovieShowtimeDTO> movieShowtimes = showtimeService.getMoviesWithShowtimesByDate(selectedDate);

        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("dateList", dateList);
        model.addAttribute("movieShowtimes", movieShowtimes);
        model.addAttribute("today", LocalDate.now());

        return "lich-chieu";
    }
}
