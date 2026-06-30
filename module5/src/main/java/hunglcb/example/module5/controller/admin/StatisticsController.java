package hunglcb.example.module5.controller.admin;

import hunglcb.example.module5.dto.response.GenreDTO;
import hunglcb.example.module5.dto.response.GenreStatsDTO;
import hunglcb.example.module5.dto.response.MemberStatsDTO;
import hunglcb.example.module5.dto.response.MovieStatsDTO;
import hunglcb.example.module5.dto.response.ShowtimeStatsDTO;
import hunglcb.example.module5.entity.Booking;
import hunglcb.example.module5.entity.Genre;
import hunglcb.example.module5.entity.Movie;
import hunglcb.example.module5.entity.Showtime;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.enums.BookingStatus;
import hunglcb.example.module5.repository.BookingRepository;
import hunglcb.example.module5.repository.GenreRepository;
import hunglcb.example.module5.repository.MovieRepository;
import hunglcb.example.module5.repository.ShowtimeRepository;
import hunglcb.example.module5.repository.TicketRepository;
import hunglcb.example.module5.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/stats")
public class StatisticsController {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    // ==================== 6.16.1 Thống kê phim - TOP 100 phim có doanh thu cao nhất ====================
    @GetMapping("/movies")
    public String movieStatistics(
            Model model,
            @RequestParam(value = "fromDate", required = false) String fromDateStr,
            @RequestParam(value = "toDate", required = false) String toDateStr,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "month", required = false) Integer month) {
        List<Movie> allMovies = movieRepository.findAll();
        
        // Parse date range if provided
        LocalDate parsedFromDate = null;
        LocalDate parsedToDate = null;
        if (fromDateStr != null && !fromDateStr.isEmpty()) {
            try {
                parsedFromDate = LocalDate.parse(fromDateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                // Invalid date format, ignore
            }
        }
        if (toDateStr != null && !toDateStr.isEmpty()) {
            try {
                parsedToDate = LocalDate.parse(toDateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                // Invalid date format, ignore
            }
        }
        final LocalDate fromDate = parsedFromDate; // Make final for lambda usage
        final LocalDate toDate = parsedToDate; // Make final for lambda usage
        
        // Tính thống kê cho từng phim: số lượng vé bán được và tổng tiền (doanh thu)
        List<MovieStatsDTO> topMovies = allMovies.stream()
                .map(movie -> {
                    long ticketCount;
                    BigDecimal totalRevenue;
                    
                    if (fromDate != null && toDate != null) {
                        // Filter theo khoảng ngày
                        ticketCount = ticketRepository.countByMovieIdAndDateRange(movie.getId(), fromDate, toDate);
                        totalRevenue = ticketRepository.sumRevenueByMovieIdAndDateRange(movie.getId(), fromDate, toDate);
                    } else if (year != null && month != null) {
                        // Filter theo tháng/năm
                        ticketCount = ticketRepository.countByMovieIdAndMonthYear(movie.getId(), year, month);
                        totalRevenue = ticketRepository.sumRevenueByMovieIdAndMonthYear(movie.getId(), year, month);
                    } else if (year != null) {
                        // Filter theo năm
                        ticketCount = ticketRepository.countByMovieIdAndYear(movie.getId(), year);
                        totalRevenue = ticketRepository.sumRevenueByMovieIdAndYear(movie.getId(), year);
                    } else {
                        // Không filter - lấy tất cả
                        ticketCount = ticketRepository.countByMovieId(movie.getId());
                        totalRevenue = ticketRepository.sumRevenueByMovieId(movie.getId());
                    }
                    
                    if (totalRevenue == null) {
                        totalRevenue = BigDecimal.ZERO;
                    }
                    
                    List<GenreDTO> genres = movie.getGenres() != null ? 
                            movie.getGenres().stream()
                                    .map(genre -> GenreDTO.builder().name(genre.getName()).build())
                                    .collect(Collectors.toList()) : new ArrayList<>();
                    
                    return MovieStatsDTO.builder()
                            .name(movie.getTitle())
                            .releaseYear(movie.getReleaseDate() != null ? 
                                    movie.getReleaseDate().getYear() : null)
                            .ticketCount(ticketCount)
                            .totalRevenue(totalRevenue)
                            .genres(genres)
                            .build();
                })
                .sorted(Comparator.comparing(MovieStatsDTO::getTotalRevenue).reversed()) // Sắp xếp theo tổng tiền giảm dần
                .collect(Collectors.toList());
        
        // Calculate summary statistics
        long totalTickets = topMovies.stream()
                .mapToLong(MovieStatsDTO::getTicketCount)
                .sum();
        
        BigDecimal totalRevenue = topMovies.stream()
                .map(MovieStatsDTO::getTotalRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        // Calculate percentage for each movie compared to top movie
        if (!topMovies.isEmpty() && topMovies.get(0).getTotalRevenue() != null 
                && topMovies.get(0).getTotalRevenue().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal topRevenue = topMovies.get(0).getTotalRevenue();
            for (MovieStatsDTO movie : topMovies) {
                if (movie.getTotalRevenue() != null && movie.getTotalRevenue().compareTo(BigDecimal.ZERO) > 0) {
                    double percentage = movie.getTotalRevenue()
                            .divide(topRevenue, 4, java.math.RoundingMode.HALF_UP)
                            .multiply(new BigDecimal(100))
                            .doubleValue();
                    movie.setPercentage(percentage);
                } else {
                    movie.setPercentage(0.0);
                }
            }
        } else {
            for (MovieStatsDTO movie : topMovies) {
                movie.setPercentage(0.0);
            }
        }
        
        // Create JSON string for chart data (top 10)
        List<MovieStatsDTO> top10ForChart = topMovies.stream().limit(10).collect(Collectors.toList());
        String chartDataJson = "[]";
        
        try {
            if (!top10ForChart.isEmpty()) {
                System.out.println("Creating chart JSON for " + top10ForChart.size() + " movies");
        StringBuilder jsonBuilder = new StringBuilder("[");
        for (int i = 0; i < top10ForChart.size(); i++) {
            MovieStatsDTO movie = top10ForChart.get(i);
            if (i > 0) jsonBuilder.append(",");
            jsonBuilder.append("{");
                    String movieName = movie.getName() != null ? movie.getName() : "N/A";
                    double revenue = movie.getTotalRevenue() != null ? movie.getTotalRevenue().doubleValue() : 0.0;
                    jsonBuilder.append("\"name\":\"").append(escapeJson(movieName)).append("\",");
                    jsonBuilder.append("\"revenue\":").append(revenue);
            jsonBuilder.append("}");
                    System.out.println("Added movie to chart JSON: " + movieName + " - " + revenue);
        }
        jsonBuilder.append("]");
                chartDataJson = jsonBuilder.toString();
                System.out.println("Chart JSON created: " + chartDataJson.substring(0, Math.min(200, chartDataJson.length())) + "...");
            } else {
                System.out.println("WARNING: top10ForChart is empty! topMovies size: " + topMovies.size());
            }
        } catch (Exception e) {
            System.err.println("Error creating chart JSON: " + e.getMessage());
            e.printStackTrace();
            chartDataJson = "[]";
        }
        
        model.addAttribute("topMovies", topMovies);
        model.addAttribute("totalTickets", totalTickets);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("chartDataJson", chartDataJson);
        model.addAttribute("pageTitle", "Thống kê phim");
        model.addAttribute("activeMenu", "stats_movie");
        model.addAttribute("selectedFromDate", fromDateStr);
        model.addAttribute("selectedToDate", toDateStr);
        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedMonth", month);
        
        return "admin/stats_movie";
    }

    // ==================== 6.16.2 Thống kê thành viên - TOP 100 thành viên tích cực ====================
    @GetMapping("/members")
    public String memberStatistics(
            Model model,
            @RequestParam(value = "fromDate", required = false) String fromDateStr,
            @RequestParam(value = "toDate", required = false) String toDateStr,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "month", required = false) Integer month) {
        List<User> allUsers = userRepository.findAll();
        
        // Parse date range if provided
        LocalDate parsedFromDate = null;
        LocalDate parsedToDate = null;
        if (fromDateStr != null && !fromDateStr.isEmpty()) {
            try {
                parsedFromDate = LocalDate.parse(fromDateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                // Invalid date format, ignore
            }
        }
        if (toDateStr != null && !toDateStr.isEmpty()) {
            try {
                parsedToDate = LocalDate.parse(toDateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                // Invalid date format, ignore
            }
        }
        final LocalDate fromDate = parsedFromDate; // Make final for lambda usage
        final LocalDate toDate = parsedToDate; // Make final for lambda usage
        
        // Tính thống kê cho từng thành viên: số lượng vé, tổng tiền, điểm tích lũy
        List<MemberStatsDTO> topMembers = allUsers.stream()
                .map(user -> {
                    // Tính số lượng vé đã mua
                    long ticketCount;
                    BigDecimal totalRevenue;
                    
                    if (fromDate != null && toDate != null) {
                        // Filter theo khoảng ngày
                        ticketCount = ticketRepository.countByUserIdAndDateRange(user.getId(), fromDate, toDate);
                        List<Booking> bookings = bookingRepository.findByUserIdAndDateRange(user.getId(), fromDate, toDate);
                        totalRevenue = bookings.stream()
                                .map(booking -> booking.getTotalPrice() != null ? booking.getTotalPrice() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                    } else if (year != null && month != null) {
                        // Filter theo tháng/năm
                        ticketCount = ticketRepository.countByUserIdAndMonthYear(user.getId(), year, month);
                        List<Booking> bookings = bookingRepository.findByUserIdAndMonthYear(user.getId(), year, month);
                        totalRevenue = bookings.stream()
                                .map(booking -> booking.getTotalPrice() != null ? booking.getTotalPrice() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                    } else if (year != null) {
                        // Filter theo năm
                        ticketCount = ticketRepository.countByUserIdAndYear(user.getId(), year);
                        List<Booking> bookings = bookingRepository.findByUserIdAndYear(user.getId(), year);
                        totalRevenue = bookings.stream()
                                .map(booking -> booking.getTotalPrice() != null ? booking.getTotalPrice() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                    } else {
                        // Không filter - lấy tất cả
                        ticketCount = ticketRepository.countByUserId(user.getId());
                        totalRevenue = bookingRepository.findByUserId(user.getId()).stream()
                                .filter(booking -> booking.getStatus() == BookingStatus.CONFIRMED)
                                .map(booking -> booking.getTotalPrice() != null ? booking.getTotalPrice() : BigDecimal.ZERO)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);
                    }
                    
                    // Điểm tích lũy
                    Integer loyaltyPoints = user.getLoyaltyPoints() != null ? user.getLoyaltyPoints() : 0;
                    
                    return MemberStatsDTO.builder()
                            .membershipCode(user.getMembershipCode())
                            .name(user.getFullName())
                            .email(user.getEmail())
                            .ticketCount(ticketCount)
                            .totalRevenue(totalRevenue)
                            .loyaltyPoints(loyaltyPoints)
                            .registrationDate(user.getCreatedAt())
                            .active(user.getActive())
                            .build();
                })
                .filter(member -> member.getTotalRevenue().compareTo(BigDecimal.ZERO) > 0) // Chỉ lấy thành viên có mua vé
                .sorted(Comparator.comparing(MemberStatsDTO::getTotalRevenue).reversed()) // Sắp xếp theo tổng tiền giảm dần
                .limit(100) // TOP 100
                .collect(Collectors.toList());
        
        // Calculate summary statistics
        long totalTickets = topMembers.stream()
                .mapToLong(MemberStatsDTO::getTicketCount)
                .sum();
        
        BigDecimal totalRevenue = topMembers.stream()
                .map(MemberStatsDTO::getTotalRevenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        long totalPoints = topMembers.stream()
                .mapToLong(m -> m.getLoyaltyPoints() != null ? m.getLoyaltyPoints() : 0)
                .sum();
        
        // Calculate percentage for each member compared to top member
        if (!topMembers.isEmpty() && topMembers.get(0).getTotalRevenue() != null 
                && topMembers.get(0).getTotalRevenue().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal topRevenue = topMembers.get(0).getTotalRevenue();
            for (MemberStatsDTO member : topMembers) {
                if (member.getTotalRevenue() != null && member.getTotalRevenue().compareTo(BigDecimal.ZERO) > 0) {
                    double percentage = member.getTotalRevenue()
                            .divide(topRevenue, 4, java.math.RoundingMode.HALF_UP)
                            .multiply(new BigDecimal(100))
                            .doubleValue();
                    member.setPercentage(percentage);
                } else {
                    member.setPercentage(0.0);
                }
            }
        } else {
            for (MemberStatsDTO member : topMembers) {
                member.setPercentage(0.0);
            }
        }
        
        // Create JSON string for chart data (top 10)
        List<MemberStatsDTO> top10ForChart = topMembers.stream().limit(10).collect(Collectors.toList());
        String chartDataJson = "[]";
        
        try {
            if (!top10ForChart.isEmpty()) {
        StringBuilder jsonBuilder = new StringBuilder("[");
        for (int i = 0; i < top10ForChart.size(); i++) {
            MemberStatsDTO member = top10ForChart.get(i);
            if (i > 0) jsonBuilder.append(",");
            jsonBuilder.append("{");
            jsonBuilder.append("\"name\":\"").append(escapeJson(member.getName() != null ? member.getName() : "N/A")).append("\",");
            jsonBuilder.append("\"revenue\":").append(member.getTotalRevenue() != null ? member.getTotalRevenue().doubleValue() : 0.0);
            jsonBuilder.append("}");
        }
        jsonBuilder.append("]");
                chartDataJson = jsonBuilder.toString();
            }
        } catch (Exception e) {
            System.err.println("Error creating member chart JSON: " + e.getMessage());
            e.printStackTrace();
            chartDataJson = "[]";
        }
        
        model.addAttribute("topMembers", topMembers);
        model.addAttribute("totalTickets", totalTickets);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalPoints", totalPoints);
        model.addAttribute("chartDataJson", chartDataJson);
        model.addAttribute("pageTitle", "Thống kê thành viên");
        model.addAttribute("activeMenu", "stats_member");
        model.addAttribute("selectedFromDate", fromDateStr);
        model.addAttribute("selectedToDate", toDateStr);
        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedMonth", month);
        
        return "admin/stats_member";
    }

    // ==================== 6.16.3 Thống kê thể loại - TOP 100 thể loại được xem nhiều nhất ====================
    @GetMapping("/genres")
    public String genreStatistics(
            Model model,
            @RequestParam(value = "fromDate", required = false) String fromDateStr,
            @RequestParam(value = "toDate", required = false) String toDateStr,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "month", required = false) Integer month) {
        List<Genre> allGenres = genreRepository.findAll();
        List<Movie> allMovies = movieRepository.findAll();
        
        // Parse date range if provided
        LocalDate parsedFromDate = null;
        LocalDate parsedToDate = null;
        if (fromDateStr != null && !fromDateStr.isEmpty()) {
            try {
                parsedFromDate = LocalDate.parse(fromDateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                // Invalid date format, ignore
            }
        }
        if (toDateStr != null && !toDateStr.isEmpty()) {
            try {
                parsedToDate = LocalDate.parse(toDateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                // Invalid date format, ignore
            }
        }
        final LocalDate fromDate = parsedFromDate; // Make final for lambda usage
        final LocalDate toDate = parsedToDate; // Make final for lambda usage
        
        // Tính thống kê cho từng thể loại: số vé bán được
        List<GenreStatsDTO> genreStats = new ArrayList<>();
        
        for (Genre genre : allGenres) {
            // Lấy tất cả phim thuộc thể loại này
            List<Movie> genreMovies = allMovies.stream()
                    .filter(movie -> movie.getGenres() != null && 
                            movie.getGenres().contains(genre))
                    .collect(Collectors.toList());
            
            // Tính tổng số vé bán được cho các phim thuộc thể loại này
            long totalTicketCount = 0;
            for (Movie movie : genreMovies) {
                long ticketCount;
                if (fromDate != null && toDate != null) {
                    ticketCount = ticketRepository.countByMovieIdAndDateRange(movie.getId(), fromDate, toDate);
                } else if (year != null && month != null) {
                    ticketCount = ticketRepository.countByMovieIdAndMonthYear(movie.getId(), year, month);
                } else if (year != null) {
                    ticketCount = ticketRepository.countByMovieIdAndYear(movie.getId(), year);
                } else {
                    ticketCount = ticketRepository.countByMovieId(movie.getId());
                }
                totalTicketCount += ticketCount;
            }
            
            // Tính số lượng phim
            long movieCount = genreMovies.size();
            
            genreStats.add(GenreStatsDTO.builder()
                    .name(genre.getName())
                    .movieCount(movieCount)
                    .totalViews(totalTicketCount) // Số vé bán được
                    .averageViews(movieCount > 0 ? (double) totalTicketCount / movieCount : 0)
                    .percentage(0.0)
                    .build());
        }
        
        // Sắp xếp theo số vé bán được giảm dần
        genreStats.sort(Comparator.comparing(GenreStatsDTO::getTotalViews).reversed());
        
        // Lấy TOP 100
        List<GenreStatsDTO> topGenres = genreStats.stream()
                .limit(100)
                .collect(Collectors.toList());
        
        // Tính tổng số vé để tính phần trăm
        long totalAllTickets = genreStats.stream()
                .mapToLong(GenreStatsDTO::getTotalViews)
                .sum();
        
        // Tính phần trăm cho từng thể loại
        for (GenreStatsDTO stats : topGenres) {
            double percentage = totalAllTickets > 0 ? 
                    (stats.getTotalViews() * 100.0 / totalAllTickets) : 0;
            stats.setPercentage(percentage);
        }
        
        // Calculate summary statistics
        long totalViews = topGenres.stream()
                .mapToLong(GenreStatsDTO::getTotalViews)
                .sum();
        
        long totalMovies = topGenres.stream()
                .mapToLong(GenreStatsDTO::getMovieCount)
                .sum();
        
        // Create JSON string for chart data (top 10)
        List<GenreStatsDTO> top10ForChart = topGenres.stream().limit(10).collect(Collectors.toList());
        String chartDataJson = "[]";
        
        try {
            if (!top10ForChart.isEmpty()) {
        StringBuilder jsonBuilder = new StringBuilder("[");
        for (int i = 0; i < top10ForChart.size(); i++) {
            GenreStatsDTO genre = top10ForChart.get(i);
            if (i > 0) jsonBuilder.append(",");
            jsonBuilder.append("{");
            jsonBuilder.append("\"name\":\"").append(escapeJson(genre.getName() != null ? genre.getName() : "N/A")).append("\",");
            jsonBuilder.append("\"views\":").append(genre.getTotalViews() != null ? genre.getTotalViews() : 0L);
            jsonBuilder.append("}");
        }
        jsonBuilder.append("]");
                chartDataJson = jsonBuilder.toString();
            }
        } catch (Exception e) {
            System.err.println("Error creating genre chart JSON: " + e.getMessage());
            e.printStackTrace();
            chartDataJson = "[]";
        }
        
        model.addAttribute("genreStats", topGenres);
        model.addAttribute("totalViews", totalViews);
        model.addAttribute("totalMovies", totalMovies);
        model.addAttribute("chartDataJson", chartDataJson);
        model.addAttribute("pageTitle", "Thống kê thể loại");
        model.addAttribute("activeMenu", "stats_genre");
        model.addAttribute("selectedFromDate", fromDateStr);
        model.addAttribute("selectedToDate", toDateStr);
        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedMonth", month);
        
        return "admin/stats_genre";
    }

    // ==================== 6.16.4 Thống kê xuất chiếu - TOP 100 xuất chiếu bán được nhiều vé nhất ====================
    @GetMapping("/showtimes")
    public String showtimeStatistics(
            Model model,
            @RequestParam(value = "fromDate", required = false) String fromDateStr,
            @RequestParam(value = "toDate", required = false) String toDateStr,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "month", required = false) Integer month) {
        List<Showtime> allShowtimes = showtimeRepository.findAll();
        
        // Parse date range if provided
        LocalDate parsedFromDate = null;
        LocalDate parsedToDate = null;
        if (fromDateStr != null && !fromDateStr.isEmpty()) {
            try {
                parsedFromDate = LocalDate.parse(fromDateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                // Invalid date format, ignore
            }
        }
        if (toDateStr != null && !toDateStr.isEmpty()) {
            try {
                parsedToDate = LocalDate.parse(toDateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                // Invalid date format, ignore
            }
        }
        final LocalDate fromDate = parsedFromDate; // Make final for lambda usage
        final LocalDate toDate = parsedToDate; // Make final for lambda usage
        
        // Tính thống kê cho từng xuất chiếu: số vé bán được
        List<ShowtimeStatsDTO> topShowtimes = allShowtimes.stream()
                .map(showtime -> {
                    long ticketCount;
                    if (fromDate != null && toDate != null) {
                        ticketCount = ticketRepository.countByShowtimeIdAndDateRange(showtime.getId(), fromDate, toDate);
                    } else if (year != null && month != null) {
                        ticketCount = ticketRepository.countByShowtimeIdAndMonthYear(showtime.getId(), year, month);
                    } else if (year != null) {
                        ticketCount = ticketRepository.countByShowtimeIdAndYear(showtime.getId(), year);
                    } else {
                        ticketCount = ticketRepository.countByShowtimeId(showtime.getId());
                    }
                    
                    String movieTitle = showtime.getMovieAvailableFormat() != null && 
                            showtime.getMovieAvailableFormat().getMovie() != null ?
                            showtime.getMovieAvailableFormat().getMovie().getTitle() : "N/A";
                    
                    String cinemaName = showtime.getRoom() != null && 
                            showtime.getRoom().getCinema() != null ?
                            showtime.getRoom().getCinema().getName() : "N/A";
                    
                    String roomName = showtime.getRoom() != null ?
                            showtime.getRoom().getName() : "N/A";
                    
                    return ShowtimeStatsDTO.builder()
                            .showtimeId(showtime.getId())
                            .movieTitle(movieTitle)
                            .cinemaName(cinemaName)
                            .roomName(roomName)
                            .startTime(showtime.getStartTime())
                            .ticketCount(ticketCount)
                            .build();
                })
                .filter(showtime -> showtime.getTicketCount() > 0) // Chỉ lấy xuất chiếu có bán vé
                .sorted(Comparator.comparing(ShowtimeStatsDTO::getTicketCount).reversed()) // Sắp xếp theo số vé giảm dần
                .limit(100) // TOP 100
                .collect(Collectors.toList());
        
        // Calculate summary statistics
        long totalTickets = topShowtimes.stream()
                .mapToLong(ShowtimeStatsDTO::getTicketCount)
                .sum();
        
        // Calculate percentage for each showtime compared to top showtime
        if (!topShowtimes.isEmpty() && topShowtimes.get(0).getTicketCount() != null 
                && topShowtimes.get(0).getTicketCount() > 0) {
            long topTicketCount = topShowtimes.get(0).getTicketCount();
            for (ShowtimeStatsDTO showtime : topShowtimes) {
                if (showtime.getTicketCount() != null && showtime.getTicketCount() > 0) {
                    double percentage = (showtime.getTicketCount() * 100.0) / topTicketCount;
                    showtime.setPercentage(percentage);
                } else {
                    showtime.setPercentage(0.0);
                }
            }
        } else {
            for (ShowtimeStatsDTO showtime : topShowtimes) {
                showtime.setPercentage(0.0);
            }
        }
        
        // Create JSON string for chart data (top 10)
        List<ShowtimeStatsDTO> top10ForChart = topShowtimes.stream().limit(10).collect(Collectors.toList());
        String chartDataJson = "[]";
        
        try {
            if (!top10ForChart.isEmpty()) {
        StringBuilder jsonBuilder = new StringBuilder("[");
        for (int i = 0; i < top10ForChart.size(); i++) {
            ShowtimeStatsDTO showtime = top10ForChart.get(i);
            if (i > 0) jsonBuilder.append(",");
            jsonBuilder.append("{");
            if (showtime.getStartTime() != null) {
                String formattedTime = showtime.getStartTime().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM HH:mm"));
                jsonBuilder.append("\"label\":\"").append(escapeJson(formattedTime)).append("\",");
            } else {
                jsonBuilder.append("\"label\":\"N/A\",");
            }
            jsonBuilder.append("\"tickets\":").append(showtime.getTicketCount() != null ? showtime.getTicketCount() : 0L);
            jsonBuilder.append("}");
        }
        jsonBuilder.append("]");
                chartDataJson = jsonBuilder.toString();
            }
        } catch (Exception e) {
            System.err.println("Error creating showtime chart JSON: " + e.getMessage());
            e.printStackTrace();
            chartDataJson = "[]";
        }
        
        model.addAttribute("topShowtimes", topShowtimes);
        model.addAttribute("totalTickets", totalTickets);
        model.addAttribute("chartDataJson", chartDataJson);
        model.addAttribute("pageTitle", "Thống kê xuất chiếu");
        model.addAttribute("activeMenu", "stats_showtime");
        model.addAttribute("selectedFromDate", fromDateStr);
        model.addAttribute("selectedToDate", toDateStr);
        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedMonth", month);
        
        return "admin/stats_showtime";
    }
    
    // Helper method to escape JSON strings
    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
}
