package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.repository.SeatRepository;
import hunglcb.example.module5.service.ISeatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SeatService implements ISeatService {
    private final SeatRepository seatRepository;
    @Override
    public List<String> getSeatNamesByIds(List<Integer> seatIds) {
        return seatRepository.findAllById(seatIds)
                .stream()
                .map(seat -> seat.getRowName() + seat.getSeatNumber())
                .toList();
    }
}
