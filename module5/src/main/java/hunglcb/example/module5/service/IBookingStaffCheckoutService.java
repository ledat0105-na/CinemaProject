package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.CreateBookingRequest;
import hunglcb.example.module5.entity.Booking;
import hunglcb.example.module5.entity.Staff;

import java.math.BigDecimal;
import java.util.List;

public interface IBookingStaffCheckoutService {
    public Booking checkout(CreateBookingRequest req, Staff staff);
}
