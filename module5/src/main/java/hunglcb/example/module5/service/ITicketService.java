package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.response.TicketInfoDTO;

public interface ITicketService {
    TicketInfoDTO getTicketInfo(Integer bookingId);
    public void printAllTicketsByBooking(Integer bookingId);
}
