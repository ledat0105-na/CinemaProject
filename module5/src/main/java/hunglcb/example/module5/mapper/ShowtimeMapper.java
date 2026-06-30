package hunglcb.example.module5.mapper;

import hunglcb.example.module5.dto.response.*;
import hunglcb.example.module5.entity.*;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ShowtimeMapper {
    ShowtimeDetailDTO toShowtimeDetailDto(Showtime showtime);


    RoomDTO toRoomDto(Room room);

    CinemaDTO toCinemaDto(Cinema cinema);

    MovieDTO toMovieDto(Movie movie);

    DayTypeDTO toDayTypeDto(DayType dayType);

}
