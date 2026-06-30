package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.dto.response.CinemaShowtimeGroupDTO;
import hunglcb.example.module5.dto.response.ShowtimeDTO;
import hunglcb.example.module5.dto.response.ShowtimeDetailDTO;
import hunglcb.example.module5.entity.Showtime;
import hunglcb.example.module5.mapper.ShowtimeMapper;
import hunglcb.example.module5.repository.ShowtimeRepository;
import hunglcb.example.module5.service.IShowtimeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ShowtimeServiceImpl implements IShowtimeService {

    @Autowired
    private ShowtimeRepository showtimeRepository;

    private final ShowtimeMapper showtimeMapper;

    public ShowtimeServiceImpl(ShowtimeMapper showtimeMapper) {
        this.showtimeMapper = showtimeMapper;
    }


    @Override
    public List<LocalDate> getShowDatesByMovieAndCinema(Integer movieId, Integer cinemaId) {
        List<String> dateStrings = showtimeRepository.findShowDatesByMovieAndCinema(movieId, cinemaId);
        LocalDate today = LocalDate.now();
        LocalDate maxDate = today.plusDays(3);

        return dateStrings.stream()
                .map(LocalDate::parse)
                .filter(date -> !date.isBefore(today) && !date.isAfter(maxDate))
                .sorted()
                .collect(Collectors.toList());
    }

    @Override
    public List<ShowtimeDTO> getShowtimesByMovieCinemaAndDate(Integer movieId, Integer cinemaId, LocalDate showDate) {
        Date sqlDate = Date.valueOf(showDate);
        List<Showtime> showtimes = showtimeRepository.findShowtimesByMovieCinemaAndDate(movieId, cinemaId, sqlDate);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime maxDateTime = now.plusDays(3);

        return showtimes.stream()
                .map(showtime -> ShowtimeDTO.builder()
                        .id(showtime.getId())
                        .startTime(showtime.getStartTime())
                        .build())
                .filter(showtime -> {
                    LocalDateTime start = showtime.getStartTime();
                    if (start == null) return false;
                    if (start.isBefore(now)) return false;
                    return !start.isAfter(maxDateTime);
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<CinemaShowtimeGroupDTO> getShowtimesGroupedByCinemaAndDate(Integer movieId) {
        List<Showtime> showtimes = showtimeRepository.findShowtimesByMovieId(movieId);

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        // Chỉ giữ lại suất chiếu trong hôm nay và chưa bắt đầu
        showtimes = showtimes.stream()
                .filter(s -> {
                    LocalDateTime start = s.getStartTime();
                    return start.toLocalDate().isEqual(today) && !start.isBefore(now);
                })
                .toList();
        
        // Group by cinema
        Map<Integer, List<Showtime>> showtimesByCinema = showtimes.stream()
                .collect(Collectors.groupingBy(s -> s.getRoom().getCinema().getId()));
        
        List<CinemaShowtimeGroupDTO> result = new ArrayList<>();
        
        for (Map.Entry<Integer, List<Showtime>> entry : showtimesByCinema.entrySet()) {
            Integer cinemaId = entry.getKey();
            List<Showtime> cinemaShowtimes = entry.getValue();
            
            if (cinemaShowtimes.isEmpty()) continue;
            
            // Get cinema info from first showtime
            var firstShowtime = cinemaShowtimes.get(0);
            String cinemaName = firstShowtime.getRoom().getCinema().getName();
            String cinemaAddress = firstShowtime.getRoom().getCinema().getAddress();
            
            // Group by date
            Map<LocalDate, List<ShowtimeDetailDTO>> showtimesByDate = cinemaShowtimes.stream()
                    .collect(Collectors.groupingBy(
                            s -> s.getStartTime().toLocalDate(),
                            LinkedHashMap::new,
                            Collectors.mapping(this::toDetailDto, Collectors.toList())
                    ));
            
            CinemaShowtimeGroupDTO group = CinemaShowtimeGroupDTO.builder()
                    .cinemaId(cinemaId)
                    .cinemaName(cinemaName)
                    .cinemaAddress(cinemaAddress)
                    .showtimesByDate(showtimesByDate)
                    .build();
            
            result.add(group);
        }
        
        return result;
    }

    @Transactional(readOnly = true)
    @Override
    public ShowtimeDetailDTO findShowtimeDetailById(Integer id) {
        Showtime showtime = showtimeRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new NoSuchElementException("Showtime not found with ID: " + id));

        // Dùng mapper rồi bổ sung các field không map tự động
        ShowtimeDetailDTO dto = showtimeMapper.toShowtimeDetailDto(showtime);

        if (showtime.getRoom() != null) {
            dto.setRoomName(showtime.getRoom().getName());
            if (showtime.getRoom().getCinema() != null) {
                dto.setCinemaName(showtime.getRoom().getCinema().getName());
                dto.setCinemaAddress(showtime.getRoom().getCinema().getAddress());
            }
        }

        if (showtime.getMovieAvailableFormat() != null) {
            if (showtime.getMovieAvailableFormat().getFormat() != null) {
                dto.setFormatName(showtime.getMovieAvailableFormat().getFormat().getName());
            }
            if (showtime.getMovieAvailableFormat().getMovie() != null && dto.getMovie() == null) {
                dto.setMovie(showtimeMapper.toMovieDto(showtime.getMovieAvailableFormat().getMovie()));
            }
        }

        return dto;
    }

    private ShowtimeDetailDTO toDetailDto(Showtime showtime) {
        return ShowtimeDetailDTO.builder()
                .id(showtime.getId())
                .startTime(showtime.getStartTime())
                .endTime(showtime.getEndTime())
                .basePrice(showtime.getBasePrice())
                .cinemaName(showtime.getRoom().getCinema().getName())
                .cinemaAddress(showtime.getRoom().getCinema().getAddress())
                .roomName(showtime.getRoom().getName())
                .formatName(showtime.getMovieAvailableFormat() != null && 
                           showtime.getMovieAvailableFormat().getFormat() != null ? 
                           showtime.getMovieAvailableFormat().getFormat().getName() : "Standard")
                .build();
    }
}


