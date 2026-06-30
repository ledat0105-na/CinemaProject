package hunglcb.example.module5.controller.admin;

import hunglcb.example.module5.entity.DayType;
import hunglcb.example.module5.entity.Genre;
import hunglcb.example.module5.entity.Movie;
import hunglcb.example.module5.entity.MovieAvailableFormat;
import hunglcb.example.module5.entity.MovieAvailableFormatId;
import hunglcb.example.module5.entity.MovieFormat;
import hunglcb.example.module5.entity.Room;
import hunglcb.example.module5.entity.Showtime;
import hunglcb.example.module5.repository.DayTypeRepository;
import hunglcb.example.module5.repository.GenreRepository;
import hunglcb.example.module5.repository.MovieAvailableFormatRepository;
import hunglcb.example.module5.repository.MovieFormatRepository;
import hunglcb.example.module5.repository.RoomRepository;
import hunglcb.example.module5.repository.ShowtimeRepository;
import hunglcb.example.module5.service.FileUploadService;
import hunglcb.example.module5.service.MovieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/movies")
public class AdminController {

    @Autowired
    private MovieService movieService;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private DayTypeRepository dayTypeRepository;

    @Autowired
    private MovieFormatRepository movieFormatRepository;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Autowired
    private MovieAvailableFormatRepository movieAvailableFormatRepository;

    @Autowired
    private FileUploadService fileUploadService;

    // ==================== 6.14.1 Xem danh sách phim ====================

    /**
     * Hiển thị danh sách phim
     */
    @GetMapping
    public String listMovies(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer genreId,
            Model model) {
        
        List<Movie> movies;
        
        // Lọc theo tên phim và thể loại
        if (search != null && !search.trim().isEmpty() && genreId != null) {
            // Lọc theo cả tên và thể loại
            List<Movie> searchResults = movieService.searchMoviesByTitle(search.trim());
            movies = searchResults.stream()
                    .filter(movie -> movie.getGenres() != null && 
                            movie.getGenres().stream()
                                    .anyMatch(genre -> genre.getId().equals(genreId)))
                    .collect(Collectors.toList());
        } else if (search != null && !search.trim().isEmpty()) {
            // Chỉ lọc theo tên
            movies = movieService.searchMoviesByTitle(search.trim());
        } else if (genreId != null) {
            // Chỉ lọc theo thể loại
            List<Movie> allMovies = movieService.getAllMovies();
            movies = allMovies.stream()
                    .filter(movie -> movie.getGenres() != null && 
                            movie.getGenres().stream()
                                    .anyMatch(genre -> genre.getId().equals(genreId)))
                    .collect(Collectors.toList());
        } else {
            // Không có bộ lọc
            movies = movieService.getAllMovies();
        }
        
        long totalMovies = movies.size();
        
        // Load danh sách thể loại cho dropdown
        List<Genre> genres = genreRepository.findAll();

        model.addAttribute("movies", movies);
        model.addAttribute("totalMovies", totalMovies);
        model.addAttribute("genres", genres);
        model.addAttribute("search", search);
        model.addAttribute("genreId", genreId);
        model.addAttribute("pageTitle", "Quản lý phim");
        model.addAttribute("activeMenu", "movies");
        return "admin/movie_list";
    }

    /**
     * Xem chi tiết phim
     */
    @GetMapping("/{id}")
    public String movieDetail(@PathVariable("id") Integer id, Model model) {
        Optional<Movie> movie = movieService.getMovieById(id);
        if (movie.isEmpty()) {
            return "redirect:/admin/movies";
        }

        model.addAttribute("movie", movie.get());
        model.addAttribute("pageTitle", "Chi tiết phim");
        model.addAttribute("activeMenu", "movies");
        return "admin/movie_detail";
    }

    // ==================== 6.14.2 Thêm mới phim ====================

    /**
     * Hiển thị form thêm phim mới
     */
    @GetMapping("/add")
    public String addMovieForm(Model model) {
        List<Genre> genres = genreRepository.findAll();
        List<Room> rooms = roomRepository.findAllByActiveTrue();
        List<DayType> dayTypes = dayTypeRepository.findAll();
        List<MovieFormat> formats = movieFormatRepository.findAll();

        model.addAttribute("movie", new Movie());
        model.addAttribute("genres", genres);
        model.addAttribute("rooms", rooms);
        model.addAttribute("dayTypes", dayTypes);
        model.addAttribute("formats", formats);
        model.addAttribute("pageTitle", "Thêm phim mới");
        model.addAttribute("activeMenu", "movies");
        model.addAttribute("isNew", true);
        return "admin/movie_form";
    }

    /**
     * Lưu phim mới
     */
    @PostMapping("/save")
    public String saveMovie(
            RedirectAttributes redirectAttributes,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String director,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String brand,
            @RequestParam Integer durationMinutes,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String releaseDate,
            @RequestParam(required = false) String posterUrl,
            @RequestParam(required = false) MultipartFile posterFile,
            @RequestParam(required = false) String trailerUrl,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) Integer[] genreIds,
            @RequestParam(required = false) Integer[] formatIds, // Các format được chọn (2D, 3D, IMAX)
            @RequestParam(required = false) Integer movieId,
            // Showtime parameters - có thể có nhiều showtime cho nhiều format
            @RequestParam(required = false) Integer[] roomIds,
            @RequestParam(required = false) Integer[] formatIdsForShowtime,
            @RequestParam(required = false) Integer[] dayTypeIds,
            @RequestParam(required = false) String[] showtimeTexts, // Mảng showtime cho mỗi format
            @RequestParam(required = false) String[] showtimeDates, // Mảng ngày chiếu cho mỗi format
            Model model
    ) {
        // Validate ngày bắt đầu khởi chiếu phải lớn hơn hoặc bằng ngày hiện tại
        if (startDate != null && !startDate.isEmpty()) {
            java.time.LocalDate sd = java.time.LocalDate.parse(startDate);
            if (sd.isBefore(java.time.LocalDate.now())) {
                model.addAttribute("dateError", "Ngày bắt đầu khởi chiếu phải lớn hơn hoặc bằng ngày hiện tại.");

                if (movieId != null) {
                    // Quay lại form chỉnh sửa nếu là cập nhật
                    return editMovieForm(movieId, model);
                } else {
                    // Quay lại form thêm mới nếu là tạo mới
                    return addMovieForm(model);
                }
            }
        }

        // Validate ngày kết thúc phải lớn hơn ngày bắt đầu (không được bằng)
        if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
            java.time.LocalDate sd = java.time.LocalDate.parse(startDate);
            java.time.LocalDate ed = java.time.LocalDate.parse(endDate);
            if (ed.isBefore(sd) || ed.isEqual(sd)) {
                model.addAttribute("dateError", "Ngày kết thúc phải lớn hơn ngày bắt đầu.");

                if (movieId != null) {
                    return editMovieForm(movieId, model);
                } else {
                    return addMovieForm(model);
                }
            }
        }

        Movie movie;

        if (movieId != null) {
            // Cập nhật phim cũ
            movie = movieService.getMovieById(movieId).orElse(new Movie());
            movie.setUpdatedAt(LocalDateTime.now());
        } else {
            // Tạo phim mới
            movie = new Movie();
            movie.setCreatedAt(LocalDateTime.now());
            movie.setUpdatedAt(LocalDateTime.now());
        }

        // Set thông tin phim
        movie.setTitle(title);
        movie.setDescription(description);
        movie.setDirector(director);
        movie.setActor(actor);
        movie.setBrand(brand);
        movie.setDurationMinutes(durationMinutes);
        movie.setLanguage(language);
        movie.setTrailerUrl(trailerUrl);

        // Xử lý upload poster: ưu tiên file upload, nếu không có thì dùng URL
        if (posterFile != null && !posterFile.isEmpty()) {
            try {
                // Upload ảnh lên Cloudinary
                String uploadedUrl = fileUploadService.uploadPoster(posterFile, title);
                movie.setPosterUrl(uploadedUrl);
            } catch (Exception e) {
                System.err.println("Error uploading poster: " + e.getMessage());
                e.printStackTrace();
                redirectAttributes.addFlashAttribute("error", "Có lỗi xảy ra khi upload ảnh poster: " + e.getMessage());
                if (movieId != null) {
                    return "redirect:/admin/movies/" + movieId + "/edit";
                } else {
                    return "redirect:/admin/movies/add";
                }
            }
        } else if (posterUrl != null && !posterUrl.trim().isEmpty()) {
            // Nếu không có file upload nhưng có URL, sử dụng URL
            movie.setPosterUrl(posterUrl);
        }
        // Nếu cả hai đều không có, giữ nguyên posterUrl cũ (khi edit) hoặc null (khi tạo mới)

        // Set start date (Từ ngày)
        if (startDate != null && !startDate.isEmpty()) {
            movie.setStartDate(java.time.LocalDate.parse(startDate));
        }

        // Set end date (Đến ngày)
        if (endDate != null && !endDate.isEmpty()) {
            movie.setEndDate(java.time.LocalDate.parse(endDate));
        }

        // Set release date (Ngày phát hành - có thể trùng với start_date)
        if (releaseDate != null && !releaseDate.isEmpty()) {
            movie.setReleaseDate(java.time.LocalDate.parse(releaseDate));
        } else if (startDate != null && !startDate.isEmpty()) {
            // Nếu không có release_date, mặc định dùng start_date
            movie.setReleaseDate(java.time.LocalDate.parse(startDate));
        }

        // Status không còn được sử dụng, chỉ xét từ ngày bắt đầu và kết thúc

        // Set genres
        if (genreIds != null && genreIds.length > 0) {
            List<Genre> selectedGenres = genreRepository.findAllById(Arrays.asList(genreIds));
            movie.setGenres(selectedGenres);
        } else {
            movie.setGenres(Collections.emptyList());
        }

        try {
            // Lưu phim trước (luôn lưu phim dù có lỗi showtime)
            movieService.saveMovie(movie);
            Integer savedMovieId = movie.getId(); // Lấy ID của phim vừa lưu
            
            // Xử lý các format được chọn (movie_available_formats)
            if (formatIds != null && formatIds.length > 0) {
                // Lưu các format được chọn
                for (Integer formatId : formatIds) {
                    MovieAvailableFormat existing = movieAvailableFormatRepository
                            .findById_MovieIdAndId_FormatId(savedMovieId, formatId);
                    if (existing == null) {
                        // Tạo mới MovieAvailableFormat
                        MovieFormat format = movieFormatRepository.findById(formatId).orElseThrow();
                        MovieAvailableFormatId mafId = new MovieAvailableFormatId(savedMovieId, formatId);
                        MovieAvailableFormat maf = MovieAvailableFormat.builder()
                                .id(mafId)
                                .movie(movie)
                                .format(format)
                                .build();
                        movieAvailableFormatRepository.save(maf);
                    }
                }
                
                // Xóa các format không được chọn nữa (nếu có)
                List<MovieAvailableFormat> currentFormats = movieAvailableFormatRepository.findAll().stream()
                        .filter(maf -> maf.getMovie().getId().equals(savedMovieId))
                        .collect(Collectors.toList());
                
                for (MovieAvailableFormat maf : currentFormats) {
                    if (!Arrays.asList(formatIds).contains(maf.getFormat().getId())) {
                        // Kiểm tra xem format này có showtime không
                        if (maf.getShowtimes() == null || maf.getShowtimes().isEmpty()) {
                            movieAvailableFormatRepository.delete(maf);
                        }
                    }
                }
            }
            
            // Xử lý thêm showtime cho từng format
            int totalShowtimeCount = 0;
            List<String> showtimeErrors = new ArrayList<>();
            
            if (roomIds != null && formatIdsForShowtime != null && dayTypeIds != null 
                    && showtimeTexts != null && showtimeDates != null) {
                
                // Xử lý từng format
                for (int i = 0; i < formatIdsForShowtime.length; i++) {
                    if (i >= roomIds.length || i >= dayTypeIds.length || i >= showtimeTexts.length || i >= showtimeDates.length) {
                        continue;
                    }
                    
                    Integer roomId = roomIds[i];
                    Integer formatId = formatIdsForShowtime[i];
                    Integer dayTypeId = dayTypeIds[i];
                    String showtimeText = showtimeTexts[i];
                    String showtimeDate = showtimeDates[i]; // Sử dụng ngày chiếu cụ thể cho từng format
                    
                    if (roomId != null && formatId != null && dayTypeId != null 
                            && showtimeText != null && !showtimeText.trim().isEmpty()
                            && showtimeDate != null && !showtimeDate.trim().isEmpty()) {
                        try {
                            System.out.println("Saving showtimes - MovieId: " + savedMovieId + 
                                             ", RoomId: " + roomId + 
                                             ", FormatId: " + formatId + 
                                             ", DayTypeId: " + dayTypeId + 
                                             ", ShowtimeText: " + showtimeText + 
                                             ", ShowtimeDate: " + showtimeDate);
                            int count = saveShowtimes(savedMovieId, roomId, formatId, dayTypeId, 
                                             showtimeText, showtimeDate, durationMinutes);
                            totalShowtimeCount += count;
                            System.out.println("Showtimes saved successfully. Count: " + count);
                        } catch (IllegalArgumentException e) {
                            // Lỗi validation showtime
                            System.err.println("Showtime validation error for format " + formatId + ": " + e.getMessage());
                            showtimeErrors.add("Format " + formatId + ": " + e.getMessage());
                        } catch (Exception e) {
                            // Log error
                            System.err.println("Error saving showtimes for format " + formatId + ": " + e.getMessage());
                            e.printStackTrace();
                            showtimeErrors.add("Format " + formatId + ": " + e.getMessage());
                        }
                    }
                }
                
                // Nếu có lỗi, redirect về form edit
                if (!showtimeErrors.isEmpty()) {
                    redirectAttributes.addFlashAttribute("error", "Phim đã được lưu thành công nhưng có lỗi khi thêm giờ chiếu: " + String.join("; ", showtimeErrors));
                    return "redirect:/admin/movies/" + savedMovieId + "/edit";
                }
            }
            
            // Thông báo thành công
            if (movieId != null) {
                redirectAttributes.addFlashAttribute("success", "Cập nhật phim thành công!" + 
                    (totalShowtimeCount > 0 ? " Đã thêm " + totalShowtimeCount + " giờ chiếu." : ""));
            } else {
                redirectAttributes.addFlashAttribute("success", "Thêm phim mới thành công!" + 
                    (totalShowtimeCount > 0 ? " Đã thêm " + totalShowtimeCount + " giờ chiếu." : ""));
            }
        } catch (Exception e) {
            System.err.println("Error saving movie: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Có lỗi xảy ra khi lưu phim: " + e.getMessage());
            if (movieId != null) {
                return "redirect:/admin/movies/" + movieId + "/edit";
            } else {
                return "redirect:/admin/movies/add";
            }
        }
        
        return "redirect:/admin/movies";
    }
    
    /**
     * Lưu các showtime cho phim
     * @return Số lượng showtime đã lưu thành công
     */
    private int saveShowtimes(Integer movieId, Integer roomId, Integer formatId, 
                              Integer dayTypeId, String showtimeText, 
                              String startDateStr, Integer durationMinutes) {
        // Lấy hoặc tạo MovieAvailableFormat
        MovieAvailableFormat movieAvailableFormat = movieAvailableFormatRepository
                .findById_MovieIdAndId_FormatId(movieId, formatId);
        
        if (movieAvailableFormat == null) {
            // Tạo mới MovieAvailableFormat
            Movie movie = movieService.getMovieById(movieId).orElseThrow();
            MovieFormat format = movieFormatRepository.findById(formatId).orElseThrow();
            
            MovieAvailableFormatId id = new MovieAvailableFormatId(movieId, formatId);
            movieAvailableFormat = MovieAvailableFormat.builder()
                    .id(id)
                    .movie(movie)
                    .format(format)
                    .build();
            movieAvailableFormat = movieAvailableFormatRepository.save(movieAvailableFormat);
        }
        
        // Lấy các entity cần thiết
        Room room = roomRepository.findById(roomId).orElseThrow();
        DayType dayType = dayTypeRepository.findById(dayTypeId).orElseThrow();
        MovieFormat format = movieFormatRepository.findById(formatId).orElseThrow();
        
        // Parse ngày bắt đầu
        LocalDate startDate = LocalDate.parse(startDateStr);
        
        // Parse các giờ chiếu (phân cách bởi dấu ; hoặc ,)
        String[] timeStrings = showtimeText.split("[;,]");
        
        // Lấy danh sách showtime hiện có của phim để kiểm tra duplicate
        List<Showtime> existingShowtimes = showtimeRepository.findShowtimesByMovieId(movieId);
        
        // Lấy tất cả showtimes trong cùng phòng trong ngày để kiểm tra conflict và khoảng cách
        List<Showtime> roomShowtimes = showtimeRepository.findShowtimesByRoomAndDate(roomId, startDate);
        
        // Danh sách để kiểm tra duplicate trong cùng một batch
        // Lưu cả thời gian và format để kiểm tra chính xác
        List<LocalDateTime> newShowtimes = new ArrayList<>();
        // Map để lưu format của mỗi showtime trong batch (key: startTime, value: formatId)
        java.util.Map<LocalDateTime, Integer> newShowtimeFormats = new java.util.HashMap<>();
        List<String> duplicateTimes = new ArrayList<>();
        List<String> conflictTimes = new ArrayList<>();
        List<String> spacingErrorTimes = new ArrayList<>();
        
        // Thời gian dọn dẹp giữa các showtime (30 phút)
        int cleanupMinutes = 30;
        
        int savedCount = 0;
        for (String timeStr : timeStrings) {
            timeStr = timeStr.trim();
            if (timeStr.isEmpty()) continue;
            
            try {
                // Parse giờ (format: HH:mm hoặc H:mm)
                LocalTime time = LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("H:mm"));
                
                // Tạo startTime và endTime
                LocalDateTime startTime = LocalDateTime.of(startDate, time);
                LocalDateTime endTime = startTime.plusMinutes(durationMinutes);
                
                // Kiểm tra duplicate trong cùng batch (cùng room, format, dayType, time)
                boolean duplicateInBatch = newShowtimes.stream().anyMatch(st -> {
                    LocalDate stDate = st.toLocalDate();
                    LocalTime stTime = st.toLocalTime();
                    return stDate.equals(startDate) && stTime.equals(time);
                });
                
                if (duplicateInBatch) {
                    duplicateTimes.add(timeStr);
                    System.out.println("Duplicate in batch found: " + timeStr);
                    continue; // Bỏ qua duplicate trong batch
                }
                
                // Kiểm tra duplicate với existing showtimes: cùng room, dayType, format, và startTime
                boolean isDuplicate = existingShowtimes.stream().anyMatch(st -> {
                    if (st.getRoom() == null || st.getDayType() == null || st.getMovieAvailableFormat() == null) {
                        return false; // Bỏ qua nếu thiếu thông tin
                    }
                    return st.getRoom().getId().equals(roomId) &&
                           st.getDayType().getId().equals(dayTypeId) &&
                           st.getMovieAvailableFormat().getId() != null &&
                           st.getMovieAvailableFormat().getId().getMovieId().equals(movieId) &&
                           st.getMovieAvailableFormat().getId().getFormatId().equals(formatId) &&
                           st.getStartTime().equals(startTime) &&
                           st.getActive() != null && st.getActive();
                });
                
                if (isDuplicate) {
                    duplicateTimes.add(timeStr);
                    System.out.println("Showtime duplicate with existing found: " + timeStr + " at " + startTime);
                    continue; // Bỏ qua showtime đã tồn tại
                }
                
                // Kiểm tra phòng chiếu đã được sử dụng trong khung giờ đó chưa (overlap)
                // Lưu ý: Một phòng chỉ có thể có 1 showtime tại một thời điểm, không phân biệt format hay phim
                List<Showtime> conflictingShowtimes = showtimeRepository.findConflictingShowtimes(
                        roomId, startTime, endTime);
                
                // Loại bỏ các showtime của cùng phim và cùng format (đã được kiểm tra duplicate ở trên)
                conflictingShowtimes = conflictingShowtimes.stream()
                        .filter(st -> {
                            if (st.getMovieAvailableFormat() == null || st.getMovieAvailableFormat().getId() == null) {
                                return true; // Giữ lại nếu không có thông tin format
                            }
                            // Loại bỏ nếu là cùng phim và cùng format (đã được kiểm tra duplicate)
                            return !(st.getMovieAvailableFormat().getId().getMovieId().equals(movieId) &&
                                    st.getMovieAvailableFormat().getId().getFormatId().equals(formatId));
                        })
                        .collect(java.util.stream.Collectors.toList());
                
                // Cũng kiểm tra với các showtime mới đã được thêm trong batch này
                // Lưu ý: Một phòng không thể chiếu 2 phim cùng lúc, dù format khác nhau
                boolean conflictWithNewBatch = false;
                String conflictWithTime = "";
                for (LocalDateTime newSt : newShowtimes) {
                    // Tính endTime của showtime mới trong batch (cần durationMinutes)
                    LocalDateTime newStEnd = newSt.plusMinutes(durationMinutes);
                    // Kiểm tra overlap: (newStart < existingEnd) && (newEnd > existingStart)
                    if (startTime.isBefore(newStEnd) && endTime.isAfter(newSt)) {
                        conflictWithNewBatch = true;
                        conflictWithTime = newSt.format(DateTimeFormatter.ofPattern("HH:mm"));
                        // Lấy format của showtime conflict
                        Integer conflictFormatId = newShowtimeFormats.get(newSt);
                        if (conflictFormatId != null && conflictFormatId.equals(formatId)) {
                            // Cùng format - đây là duplicate (đã được kiểm tra ở trên)
                            continue;
                        }
                        break;
                    }
                }
                
                if (!conflictingShowtimes.isEmpty() || conflictWithNewBatch) {
                    String conflictMsg = timeStr;
                    if (conflictWithNewBatch) {
                        conflictMsg += " (trùng lịch với giờ " + conflictWithTime + " trong danh sách - một phòng chỉ có thể chiếu một phim tại một thời điểm)";
                    } else if (!conflictingShowtimes.isEmpty()) {
                        Showtime firstConflict = conflictingShowtimes.get(0);
                        String conflictFormat = "format khác";
                        String conflictMovie = "";
                        if (firstConflict.getMovieAvailableFormat() != null) {
                            if (firstConflict.getMovieAvailableFormat().getFormat() != null) {
                                conflictFormat = firstConflict.getMovieAvailableFormat().getFormat().getName();
                            }
                            if (firstConflict.getMovieAvailableFormat().getMovie() != null) {
                                conflictMovie = firstConflict.getMovieAvailableFormat().getMovie().getTitle();
                            }
                        }
                        conflictMsg += " (phòng đã được sử dụng bởi phim '" + conflictMovie + "' - " + conflictFormat + ")";
                    }
                    conflictTimes.add(conflictMsg);
                    System.out.println("Room conflict found for: " + timeStr + " at " + startTime);
                    continue; // Bỏ qua showtime có conflict
                }
                
                // Kiểm tra khoảng cách giữa các showtime >= (durationMinutes + 30 phút)
                boolean spacingViolation = false;
                String spacingErrorMsg = "";
                
                // Kiểm tra với các showtime hiện có trong phòng
                for (Showtime existingSt : roomShowtimes) {
                    if (existingSt.getStartTime() == null || existingSt.getEndTime() == null) {
                        continue;
                    }
                    
                    // Tính thời điểm kết thúc showtime cũ bao gồm cả 30 phút dọn dẹp
                    LocalDateTime existingEndWithCleanup = existingSt.getEndTime().plusMinutes(cleanupMinutes);
                    
                    // Kiểm tra showtime mới có đủ khoảng cách với showtime trước không
                    // Showtime mới phải bắt đầu sau khi showtime trước kết thúc + 30 phút dọn dẹp
                    if (existingSt.getEndTime().isBefore(startTime)) {
                        // Nếu showtime mới bắt đầu trước khi showtime cũ kết thúc + 30 phút dọn dẹp
                        if (startTime.isBefore(existingEndWithCleanup)) {
                            long minutesBetween = java.time.Duration.between(existingSt.getEndTime(), startTime).toMinutes();
                            spacingViolation = true;
                            spacingErrorMsg = String.format("Giờ %s quá gần với showtime trước (cần cách ít nhất %d phút sau khi suất chiếu trước kết thúc, hiện tại cách %d phút)", 
                                    timeStr, cleanupMinutes, minutesBetween);
                            break;
                        }
                    }
                    
                    // Tính thời điểm kết thúc showtime mới bao gồm cả 30 phút dọn dẹp
                    LocalDateTime endTimeWithCleanup = endTime.plusMinutes(cleanupMinutes);
                    
                    // Kiểm tra showtime mới có đủ khoảng cách với showtime sau không
                    // Showtime mới phải kết thúc + 30 phút dọn dẹp trước khi showtime sau bắt đầu
                    if (existingSt.getStartTime().isAfter(endTime)) {
                        // Nếu showtime mới kết thúc + 30 phút dọn dẹp vẫn chưa đủ trước showtime sau
                        if (endTimeWithCleanup.isAfter(existingSt.getStartTime())) {
                            long minutesBetween = java.time.Duration.between(endTime, existingSt.getStartTime()).toMinutes();
                            spacingViolation = true;
                            spacingErrorMsg = String.format("Giờ %s quá gần với showtime sau (cần cách ít nhất %d phút trước khi suất chiếu sau bắt đầu, hiện tại cách %d phút)", 
                                    timeStr, cleanupMinutes, minutesBetween);
                            break;
                        }
                    }
                }
                
                // Kiểm tra với các showtime mới trong batch (sắp xếp trước khi kiểm tra)
                if (!spacingViolation && !newShowtimes.isEmpty()) {
                    List<LocalDateTime> sortedNewShowtimes = new ArrayList<>(newShowtimes);
                    sortedNewShowtimes.sort(LocalDateTime::compareTo);
                    
                    // Tính thời điểm kết thúc showtime mới bao gồm cả 30 phút dọn dẹp
                    LocalDateTime endTimeWithCleanup = endTime.plusMinutes(cleanupMinutes);
                    
                    for (LocalDateTime newSt : sortedNewShowtimes) {
                        LocalDateTime newStEnd = newSt.plusMinutes(durationMinutes);
                        LocalDateTime newStEndWithCleanup = newStEnd.plusMinutes(cleanupMinutes);
                        
                        // Kiểm tra showtime mới có đủ khoảng cách với showtime trước trong batch
                        // Showtime mới phải bắt đầu sau khi showtime trước kết thúc + 30 phút dọn dẹp
                        if (newStEnd.isBefore(startTime)) {
                            // Nếu showtime mới bắt đầu trước khi showtime trước kết thúc + 30 phút dọn dẹp
                            if (startTime.isBefore(newStEndWithCleanup)) {
                                spacingViolation = true;
                                spacingErrorMsg = String.format("Giờ %s quá gần với giờ %s trong danh sách (cần cách ít nhất %d phút sau khi suất chiếu trước kết thúc)", 
                                        timeStr, newSt.format(DateTimeFormatter.ofPattern("HH:mm")), cleanupMinutes);
                                break;
                            }
                        }
                        
                        // Kiểm tra showtime mới có đủ khoảng cách với showtime sau trong batch
                        // Showtime mới phải kết thúc + 30 phút dọn dẹp trước khi showtime sau bắt đầu
                        if (newSt.isAfter(endTime)) {
                            // Nếu showtime mới kết thúc + 30 phút dọn dẹp vẫn chưa đủ trước showtime sau
                            if (endTimeWithCleanup.isAfter(newSt)) {
                                spacingViolation = true;
                                spacingErrorMsg = String.format("Giờ %s quá gần với giờ %s trong danh sách (cần cách ít nhất %d phút trước khi suất chiếu sau bắt đầu)", 
                                        timeStr, newSt.format(DateTimeFormatter.ofPattern("HH:mm")), cleanupMinutes);
                                break;
                            }
                        }
                    }
                }
                
                if (spacingViolation) {
                    spacingErrorTimes.add(timeStr + " (" + spacingErrorMsg + ")");
                    System.out.println("Spacing violation: " + spacingErrorMsg);
                    continue; // Bỏ qua showtime vi phạm khoảng cách
                }
                
                // Thêm vào danh sách để kiểm tra duplicate trong batch
                newShowtimes.add(startTime);
                newShowtimeFormats.put(startTime, formatId); // Lưu format để kiểm tra sau
                
                // Tạo Showtime với giá vé mặc định (sẽ được cập nhật ở phần bán vé)
                Showtime showtime = Showtime.builder()
                        .room(room)
                        .dayType(dayType)
                        .movieAvailableFormat(movieAvailableFormat)
                        .startTime(startTime)
                        .endTime(endTime)
                        .basePrice(BigDecimal.ZERO) // Giá vé sẽ được quản lý ở phần bán vé
                        .copiedDaySurcharge(dayType.getSurchargePrice() != null ? 
                                           dayType.getSurchargePrice() : BigDecimal.ZERO)
                        .copiedFormatSurcharge(format.getSurchargePrice() != null ? 
                                              format.getSurchargePrice() : BigDecimal.ZERO)
                        .active(true)
                        .build();
                
                showtimeRepository.save(showtime);
                savedCount++;
                System.out.println("Showtime saved: " + timeStr + " at " + startTime);
                
                // Cập nhật danh sách roomShowtimes để kiểm tra showtime tiếp theo
                roomShowtimes.add(showtime);
            } catch (Exception e) {
                System.err.println("Error parsing time: " + timeStr + " - " + e.getMessage());
                e.printStackTrace();
                // Tiếp tục với giờ tiếp theo
            }
        }
        
        // Tổng hợp tất cả lỗi và throw exception
        List<String> allErrors = new ArrayList<>();
        
        if (!duplicateTimes.isEmpty()) {
            allErrors.add("Các giờ chiếu sau đã tồn tại hoặc bị trùng (cùng phòng, định dạng, loại ngày và giờ): " + String.join(", ", duplicateTimes));
        }
        
        if (!conflictTimes.isEmpty()) {
            allErrors.add("Các giờ chiếu sau bị trùng lịch với showtime khác trong cùng phòng: " + String.join(", ", conflictTimes));
        }
        
        if (!spacingErrorTimes.isEmpty()) {
            allErrors.add("Các giờ chiếu sau không đủ khoảng cách (cần cách nhau ít nhất " + cleanupMinutes + " phút sau khi suất chiếu trước kết thúc): " + String.join("; ", spacingErrorTimes));
        }
        
        if (!allErrors.isEmpty()) {
            String errorMessage = String.join(". ", allErrors);
            System.err.println(errorMessage);
            throw new IllegalArgumentException(errorMessage);
        }
        
        return savedCount;
    }

    // ==================== 6.14.3 Chỉnh sửa phim ====================

    /**
     * Hiển thị form chỉnh sửa phim
     */
    @GetMapping("/{id}/edit")
    public String editMovieForm(@PathVariable("id") Integer id, Model model) {
        Optional<Movie> movie = movieService.getMovieById(id);

        if (movie.isEmpty()) {
            return "redirect:/admin/movies";
        }

        List<Genre> genres = genreRepository.findAll();
        List<Room> rooms = roomRepository.findAllByActiveTrue();
        List<DayType> dayTypes = dayTypeRepository.findAll();
        List<MovieFormat> formats = movieFormatRepository.findAll();
        
        // Lấy danh sách format đã chọn cho phim này
        List<Integer> selectedFormatIds = new ArrayList<>();
        if (movie.get().getAvailableFormats() != null) {
            selectedFormatIds = movie.get().getAvailableFormats().stream()
                    .map(maf -> maf.getFormat().getId())
                    .collect(Collectors.toList());
        }
        
        // Load showtimes hiện có của phim
        List<Showtime> existingShowtimes = new ArrayList<>();
        String existingShowtimesData = ""; // String chứa giờ chiếu đã format, phân cách bởi dấu ;
        try {
            existingShowtimes = showtimeRepository.findShowtimesByMovieId(id);
            System.out.println("Loading edit form for movie ID: " + id);
            System.out.println("Found " + existingShowtimes.size() + " existing showtimes");
            
            // Lọc và xử lý showtimes để tránh lỗi
            List<Showtime> validShowtimes = new ArrayList<>();
            List<String> showtimeTimes = new ArrayList<>(); // Danh sách giờ chiếu đã format
            
            for (Showtime st : existingShowtimes) {
                try {
                    // Kiểm tra các field cần thiết
                    if (st.getRoom() == null || st.getDayType() == null) {
                        System.out.println("Skipping showtime ID " + st.getId() + " - missing room or dayType");
                        continue;
                    }
                    
                    // Nếu MovieAvailableFormat null, bỏ qua hoặc tạo mới
                    if (st.getMovieAvailableFormat() == null) {
                        System.out.println("Warning: Showtime ID " + st.getId() + " has null MovieAvailableFormat");
                        // Có thể bỏ qua hoặc tạo MovieAvailableFormat nếu cần
                        // Tạm thời bỏ qua để tránh lỗi
                        continue;
                    }
                    
                    validShowtimes.add(st);
                    
                    // Format giờ chiếu thành HH:mm
                    if (st.getStartTime() != null) {
                        String timeStr = st.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm"));
                        showtimeTimes.add(timeStr);
                    }
                    
                    System.out.println("  - Showtime ID: " + st.getId() + 
                                     ", Time: " + st.getStartTime() + 
                                     ", Room: " + st.getRoom().getId() +
                                     ", Format: " + (st.getMovieAvailableFormat() != null && st.getMovieAvailableFormat().getId() != null ? 
                                         st.getMovieAvailableFormat().getId().getFormatId() : "null") +
                                     ", DayType: " + st.getDayType().getId());
                } catch (Exception e) {
                    System.err.println("Error processing showtime ID " + st.getId() + ": " + e.getMessage());
                    e.printStackTrace();
                }
            }
            existingShowtimes = validShowtimes;
            
            // Tạo string chứa giờ chiếu đã format, phân cách bởi dấu ;
            // Format: "time1:roomId:formatId:dayTypeId;time2:roomId:formatId:dayTypeId"
            List<String> showtimeDataList = new ArrayList<>();
            for (Showtime st : validShowtimes) {
                if (st.getStartTime() != null && st.getRoom() != null && st.getDayType() != null 
                    && st.getMovieAvailableFormat() != null && st.getMovieAvailableFormat().getId() != null) {
                    String timeStr = st.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm"));
                    String data = timeStr + ":" + st.getRoom().getId() + ":" + 
                                 st.getMovieAvailableFormat().getId().getFormatId() + ":" + 
                                 st.getDayType().getId();
                    showtimeDataList.add(data);
                }
            }
            if (!showtimeDataList.isEmpty()) {
                existingShowtimesData = String.join(";", showtimeDataList);
            }
            System.out.println("Formatted existing showtimes data: " + existingShowtimesData);
        } catch (Exception e) {
            System.err.println("Error loading showtimes: " + e.getMessage());
            e.printStackTrace();
            existingShowtimes = new ArrayList<>();
        }

        model.addAttribute("movie", movie.get());
        model.addAttribute("genres", genres);
        model.addAttribute("rooms", rooms);
        model.addAttribute("dayTypes", dayTypes);
        model.addAttribute("formats", formats);
        model.addAttribute("selectedFormatIds", selectedFormatIds); // Danh sách format đã chọn
        model.addAttribute("existingShowtimes", existingShowtimes);
        model.addAttribute("existingShowtimesData", existingShowtimesData); // String đã format sẵn
        model.addAttribute("pageTitle", "Chỉnh sửa phim");
        model.addAttribute("activeMenu", "movies");
        model.addAttribute("isNew", false);
        // Sử dụng cùng form với trang thêm mới phim để giao diện và logic lịch chiếu đồng nhất
        return "admin/movie_form";
    }

    /**
     * Xóa phim
     */
    @PostMapping("/{id}/delete")
    public String deleteMovie(@PathVariable("id") Integer id, RedirectAttributes redirectAttributes) {
        try {
            movieService.deleteMovie(id);
            redirectAttributes.addFlashAttribute("success", "Xóa phim thành công!");
        } catch (Exception e) {
            System.err.println("Error deleting movie: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Có lỗi xảy ra khi xóa phim: " + e.getMessage());
        }
        return "redirect:/admin/movies";
    }

    /**
     * API endpoint để lấy các showtime hiện có trong phòng/ngày
     * Dùng để hiển thị trong form thêm showtime, tránh trùng lịch
     */
    @GetMapping("/showtimes/existing")
    @ResponseBody
    public ResponseEntity<List<Map<String, String>>> getExistingShowtimes(
            @RequestParam Integer roomId,
            @RequestParam String date) {
        try {
            System.out.println("=== getExistingShowtimes called ===");
            System.out.println("roomId: " + roomId);
            System.out.println("date: " + date);
            
            LocalDate showDate = LocalDate.parse(date);
            System.out.println("Parsed date: " + showDate);
            
            List<Showtime> showtimes = showtimeRepository.findShowtimesByRoomAndDate(roomId, showDate);
            System.out.println("Found " + showtimes.size() + " showtimes");
            
            List<Map<String, String>> result = showtimes.stream()
                    .map(st -> {
                        Map<String, String> item = new java.util.HashMap<>();
                        item.put("time", st.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm")));
                        
                        // Tính endTime từ startTime + duration của phim
                        String endTimeStr = "";
                        if (st.getMovieAvailableFormat() != null && 
                            st.getMovieAvailableFormat().getMovie() != null) {
                            Integer durationMinutes = st.getMovieAvailableFormat().getMovie().getDurationMinutes();
                            if (durationMinutes != null) {
                                LocalDateTime endTime = st.getStartTime().plusMinutes(durationMinutes);
                                endTimeStr = endTime.format(DateTimeFormatter.ofPattern("HH:mm"));
                            }
                        }
                        // Nếu không có duration, thử lấy từ endTime field (nếu có)
                        if (endTimeStr.isEmpty() && st.getEndTime() != null) {
                            endTimeStr = st.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm"));
                        }
                        item.put("endTime", endTimeStr);
                        
                        String formatName = "Unknown";
                        if (st.getMovieAvailableFormat() != null && 
                            st.getMovieAvailableFormat().getFormat() != null) {
                            formatName = st.getMovieAvailableFormat().getFormat().getName();
                        }
                        item.put("format", formatName);
                        String movieTitle = "Unknown";
                        if (st.getMovieAvailableFormat() != null && 
                            st.getMovieAvailableFormat().getMovie() != null) {
                            movieTitle = st.getMovieAvailableFormat().getMovie().getTitle();
                        }
                        item.put("movie", movieTitle);
                        System.out.println("Showtime: " + item.get("time") + " - " + endTimeStr + " - " + formatName + " - " + movieTitle);
                        return item;
                    })
                    .collect(Collectors.toList());
            
            System.out.println("Returning " + result.size() + " showtimes");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            System.err.println("Error getting existing showtimes: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.ok(Collections.emptyList());
        }
    }
}
