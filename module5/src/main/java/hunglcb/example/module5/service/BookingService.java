package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.response.TicketHistoryResponse;
import hunglcb.example.module5.repository.BookingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BookingService implements IBookingService{
    @Autowired
    BookingRepository bookingRepository;

    @Override
    public List<TicketHistoryResponse> getTicketHistoryByUserID(Integer id) {
        return bookingRepository.findAllTicketHistory(id);
    }

    @Override
    public List<TicketHistoryResponse> searchTicketHistoryByUserID(Integer id, String keyword) {
        return bookingRepository.searchTicketHistory(id, keyword);
    }
}
