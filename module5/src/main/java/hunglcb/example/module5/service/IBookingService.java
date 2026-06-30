package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.response.TicketHistoryResponse;

import java.util.List;

public interface IBookingService {
    List<TicketHistoryResponse> getTicketHistoryByUserID(Integer id);
    List<TicketHistoryResponse> searchTicketHistoryByUserID(Integer id, String keyword);
}
