package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.Room;
import hunglcb.example.module5.entity.Seat;
import hunglcb.example.module5.entity.SeatType;
import hunglcb.example.module5.repository.RoomRepository;
import hunglcb.example.module5.repository.SeatRepository;
import hunglcb.example.module5.repository.SeatTypeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RoomService {
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private SeatTypeRepository seatTypeRepository;
    @Autowired
    private SeatRepository seatRepository;

    public void createSeatsForRoom(Room room) {
        int capacity = room.getCapacity();
        int seatsPerRow = 12; // Bạn có thể đổi thành 10 hoặc 15 tùy ý
        int rows = (int) Math.ceil((double) capacity / seatsPerRow);

        char rowChar = 'A';
        int seatNumber = 1;

        SeatType regularType = seatTypeRepository.findByName("Thường");
        SeatType vipType = seatTypeRepository.findByName("VIP");

        List<Seat> seats = new ArrayList<>();

        int seatIndex = 0;
        while (seatIndex < capacity) {  // <-- Sửa quan trọng: dùng while thay for
            Seat seat = new Seat();
            seat.setRoom(room);

            // 2 hàng cuối là VIP (từ hàng I trở đi là VIP - bạn có thể đổi)
            boolean isVipRow = (rowChar >= 'I');

            seat.setSeatType(isVipRow ? vipType : regularType);
            seat.setRowName(String.valueOf(rowChar));
            seat.setSeatNumber(seatNumber);
            seat.setActive(true);

            seats.add(seat);

            seatNumber++;
            seatIndex++;  // <-- tăng seatIndex mỗi lần tạo ghế

            if (seatNumber > seatsPerRow) {
                seatNumber = 1;
                rowChar++;
            }
        }

        seatRepository.saveAll(seats);
    }
}