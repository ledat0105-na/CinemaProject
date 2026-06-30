package hunglcb.example.module5.controller;


import hunglcb.example.module5.dto.response.ShowtimeDetailDTO;
import hunglcb.example.module5.entity.Movie;
import hunglcb.example.module5.service.impl.MovieServiceImpl;
import hunglcb.example.module5.service.impl.ShowtimeServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import hunglcb.example.module5.dto.request.MovieShowtimeDTO;
import hunglcb.example.module5.service.ShowtimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/staff/showtimes")
@RequiredArgsConstructor
public class  ShowtimeController {
    private MovieServiceImpl movieService;
    @Autowired
    private ShowtimeService showtimeService;
    @Autowired
    public ShowtimeController(MovieServiceImpl movieService) {
        this.movieService = movieService;
    }

    @Autowired
    private ShowtimeServiceImpl showtimeServiceIml; // Service để lấy Entity
    @GetMapping
    public String getShowtimesByDate(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            Model model)
    {
        // 1. Logic tạo danh sách ngày (Hôm nay + 3 ngày tiếp theo)
        List<String> availableDates = generateNextFourDays();

        // 2. Xác định ngày được chọn
        LocalDate selectedDate = (date != null) ? date : LocalDate.now();

        // 3. Lấy dữ liệu phim và suất chiếu
        // (Giả sử MovieService.getMoviesWithShowtimesByDate() đã được triển khai)
        List<Movie> movies = movieService.getMoviesWithShowtimesByDate(selectedDate);

        // 4. Truyền dữ liệu vào Model
        model.addAttribute("movies", movies);
        model.addAttribute("availableDates", availableDates); // <-- Thêm danh sách ngày
        model.addAttribute("selectedDate", selectedDate.toString()); // Truyền ngày đã chọn dưới dạng String

        return "showtimes/list";
    }

    private List<String> generateNextFourDays() {
        List<String> dates = new ArrayList<>();
        LocalDate today = LocalDate.now();

        // Locale Tiếng Việt
        Locale viLocale = new Locale("vi", "VN");

        // Định dạng hiển thị tên thứ + ngày
        DateTimeFormatter displayFormatter = DateTimeFormatter.ofPattern("EEEE, dd/MM", viLocale);
        DateTimeFormatter valueFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int i = 0; i < 4; i++) {
            LocalDate futureDate = today.plusDays(i);

            String display = futureDate.format(displayFormatter);   // ví dụ: "Thứ tư, 11/12"
            String value = futureDate.format(valueFormatter);

            // Custom hóa cho ngày đặc biệt
            if (i == 0) {
                display = "Hôm nay, " + futureDate.format(DateTimeFormatter.ofPattern("dd/MM"));
            } else if (i == 1) {
                display = "Ngày mai, " + futureDate.format(DateTimeFormatter.ofPattern("dd/MM"));
            }

            // "2025-12-11|Hôm nay, 11/12"
            dates.add(value + "|" + display);
        }
        return dates;
    }

    @GetMapping("/{id}")
    public String getShowtimeDetails(@PathVariable Integer id, Model model) {

        // Gọi Service, Service sẽ trả về DTO đã được Map
        ShowtimeDetailDTO showtimeDTO = showtimeServiceIml.findShowtimeDetailById(id);

        model.addAttribute("showtime", showtimeDTO); // Truyền DTO an toàn vào Model

        return "staff/seat-selection";
    }

}
