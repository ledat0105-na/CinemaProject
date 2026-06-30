package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.dto.response.CinemaDTO;
import hunglcb.example.module5.entity.Cinema;
import hunglcb.example.module5.repository.CinemaRepository;
import hunglcb.example.module5.service.ICinemaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CinemaServiceImpl implements ICinemaService {

    @Autowired
    private CinemaRepository cinemaRepository;


    @Override
    public List<CinemaDTO> getCinemasByMovieId(Integer movieId) {
        List<Cinema> cinemas = cinemaRepository.findCinemasByMovieId(movieId);
        return cinemas.stream()
                .map(cinema -> CinemaDTO.builder()
                        .id(cinema.getId())
                        .name(cinema.getName())
                        .build())
                .collect(Collectors.toList());
    }
}


