package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.response.PointHistoryResponse;

import java.util.List;


public interface IPointHistoryService {
    List<PointHistoryResponse> getPointHistory(Integer id, Integer page, Integer size);
}
