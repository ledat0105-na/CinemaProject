package hunglcb.example.module5.service;

import java.util.List;

public interface ISeatService {
    List<String> getSeatNamesByIds(List<Integer> seatIds);
}
