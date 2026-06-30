package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.response.CinemaDTO;

import java.util.List;

public interface ICinemaService {

    
    List<CinemaDTO> getCinemasByMovieId(Integer movieId);
}


