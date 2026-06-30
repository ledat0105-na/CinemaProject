package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.dto.request.CreateBookingRequest;
import hunglcb.example.module5.entity.*;
import hunglcb.example.module5.enums.BookingStatus;
import hunglcb.example.module5.enums.PaymentStatus;
import hunglcb.example.module5.repository.*;
import hunglcb.example.module5.service.IBookingStaffCheckoutService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingStaffCheckoutService implements IBookingStaffCheckoutService {
    private final StaffBookingService bookingService;

    public BookingStaffCheckoutService(StaffBookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Override
    @Transactional
    public Booking checkout(CreateBookingRequest req, Staff staff) {
        return bookingService.createBooking(req, staff);
    }
}
