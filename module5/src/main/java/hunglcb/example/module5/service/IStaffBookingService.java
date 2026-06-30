package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.CreateBookingRequest;
import hunglcb.example.module5.dto.response.BookingDetailDTO;
import hunglcb.example.module5.dto.response.SeatDTO;
import hunglcb.example.module5.entity.Booking;
import hunglcb.example.module5.entity.Staff;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface IStaffBookingService {
    List<SeatDTO> getSeatsForShowtime(Integer showtimeId);
    Booking createBooking(CreateBookingRequest request, Staff staff);
    Page<BookingDetailDTO> getAllBookings(Pageable pageable);
    Page<BookingDetailDTO> searchBookings(String keyword, Pageable pageable);
}
