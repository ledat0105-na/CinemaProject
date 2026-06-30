package hunglcb.example.module5.controller.admin;

import hunglcb.example.module5.entity.Room;
import hunglcb.example.module5.entity.Seat;
import hunglcb.example.module5.entity.SeatType;
import hunglcb.example.module5.repository.*;
import hunglcb.example.module5.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
@RequestMapping("/admin/staff")
@RequiredArgsConstructor
public class RoomController {

    private final RoomRepository roomRepository;
    private final CinemaRepository cinemaRepository;
    private final SeatRepository seatRepository;
    private final SeatTypeRepository seatTypeRepository;

    @Autowired
    private RoomService roomService;

    // ====================== DANH SÁCH PHÒNG CHIẾU ======================
    @GetMapping("/rooms")
    public String listRooms(
            @RequestParam(required = false) Integer id,
            @RequestParam(required = false) Integer cinemaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        Page<Room> roomPage;

        if (id != null && id > 0) {
            Optional<Room> optionalRoom = roomRepository.findById(id);
            if (optionalRoom.isPresent()) {
                roomPage = new PageImpl<>(List.of(optionalRoom.get()), pageable, 1);
                model.addAttribute("message", "Tìm thấy phòng chiếu ID = " + id);
            } else {
                roomPage = Page.empty(pageable);
                model.addAttribute("message", "Không tìm thấy phòng chiếu với ID = " + id);
            }
        } else if (cinemaId != null && cinemaId > 0) {
            roomPage = roomRepository.findByCinemaId(cinemaId, pageable);
            model.addAttribute("message", "Phòng chiếu của rạp: " + cinemaRepository.findById(cinemaId).map(c -> c.getName()).orElse("Không tìm thấy rạp"));
        } else {
            roomPage = roomRepository.findAll(pageable);
            model.addAttribute("message", "Danh sách tất cả phòng chiếu");
        }

        model.addAttribute("roomPage", roomPage);
        model.addAttribute("cinemas", cinemaRepository.findAll());
        model.addAttribute("selectedCinemaId", cinemaId);
        model.addAttribute("searchId", id);

        return "admin/staff/rooms";
    }

    // ====================== THÊM / SỬA PHÒNG ======================
    @GetMapping("/rooms/add")
    public String showAddForm(Model model) {
        model.addAttribute("room", new Room());
        model.addAttribute("cinemas", cinemaRepository.findAll());
        return "admin/staff/room-form";
    }

    @GetMapping("/rooms/edit/{id}")
    public String showEditForm(@PathVariable Integer id, Model model) {
        Room room = roomRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Phòng không tồn tại"));
        model.addAttribute("room", room);
        model.addAttribute("cinemas", cinemaRepository.findAll());
        return "admin/staff/room-form";
    }

    @PostMapping("/rooms/save")
    public String saveRoom(@Valid @ModelAttribute("room") Room room,
                           BindingResult result,
                           Model model,
                           RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            model.addAttribute("cinemas", cinemaRepository.findAll());
            return "admin/staff/room-form";
        }

        Integer currentId = room.getId();
        Long cinemaId = room.getCinema().getId().longValue();
        String roomName = room.getName().trim();

        Optional<Room> existingRoom = roomRepository.findByCinemaIdAndNameIgnoreCase(cinemaId, roomName, currentId);
        if (existingRoom.isPresent()) {
            result.rejectValue("name", "error.room", "Tên phòng \"" + roomName + "\" đã tồn tại trong rạp này!");
        }

        if (result.hasErrors()) {
            model.addAttribute("cinemas", cinemaRepository.findAll());
            return "admin/staff/room-form";
        }

        if (currentId == null) {
            room.setActive(true);
        }

        Room savedRoom = roomRepository.save(room);

        if (savedRoom.getCapacity() != null && savedRoom.getCapacity() > 0) {
            List<Seat> existingSeats = seatRepository.findByRoomId(savedRoom.getId());
            if (existingSeats == null || existingSeats.isEmpty()) {
                roomService.createSeatsForRoom(savedRoom);
                redirectAttributes.addFlashAttribute("message",
                        "Lưu phòng thành công và đã tự động tạo " + savedRoom.getCapacity() + " ghế!");
            } else {
                redirectAttributes.addFlashAttribute("message", "Lưu phòng thành công!");
            }
        } else {
            redirectAttributes.addFlashAttribute("message", "Lưu phòng thành công!");
        }

        return "redirect:/admin/staff/rooms";
    }

    @GetMapping("/rooms/delete/{id}")
    public String deleteRoom(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        Room room = roomRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Phòng không tồn tại"));
        room.setActive(false);
        roomRepository.save(room);
        redirectAttributes.addFlashAttribute("message", "Đã vô hiệu hóa phòng chiếu!");
        return "redirect:/admin/staff/rooms";
    }

    // ====================== CHI TIẾT GHẾ ======================
    @GetMapping("/rooms/seats/{id}")
    public String showSeats(@PathVariable Integer id, Model model) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Phòng không tồn tại"));

        List<Seat> seats = seatRepository.findByRoomIdOrderByRowNameAscSeatNumberAsc(id);

        long regularCount = seats.stream()
                .filter(s -> s.getSeatType() != null && "Thường".equals(s.getSeatType().getName()))
                .count();
        long vipCount = seats.stream()
                .filter(s -> s.getSeatType() != null && "VIP".equals(s.getSeatType().getName()))
                .count();

        model.addAttribute("room", room);
        model.addAttribute("seats", seats);
        model.addAttribute("regularCount", regularCount);
        model.addAttribute("vipCount", vipCount);
        model.addAttribute("seatTypes", seatTypeRepository.findAll());

        return "admin/staff/room-seats";
    }

    // ====================== THÊM GHẾ MỚI TRÊN TRANG ======================

    // ====================== SỬA GHẾ TRÊN TRANG ======================
    @GetMapping("/rooms/seats/edit/{seatId}")
    public String showEditSeatInPage(@PathVariable Integer seatId, Model model) {
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new IllegalArgumentException("Ghế không tồn tại"));

        Room room = seat.getRoom();
        List<Seat> seats = seatRepository.findByRoomIdOrderByRowNameAscSeatNumberAsc(room.getId());

        long regularCount = seats.stream()
                .filter(s -> s.getSeatType() != null && "Thường".equals(s.getSeatType().getName()))
                .count();
        long vipCount = seats.size() - regularCount;

        model.addAttribute("room", room);
        model.addAttribute("seats", seats);
        model.addAttribute("regularCount", regularCount);
        model.addAttribute("vipCount", vipCount);
        model.addAttribute("editSeat", seat);
        model.addAttribute("seatTypes", seatTypeRepository.findAll());
        model.addAttribute("showEditForm", true);

        return "admin/staff/room-seats";
    }

    // ====================== LƯU GHẾ (THÊM HOẶC SỬA) ======================
    @PostMapping("/rooms/seats/save")
    public String saveSeatFromPage(@Valid @ModelAttribute Seat seat,
                                   BindingResult result,
                                   @RequestParam(required = false) Boolean isNew,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {

        Room room = seat.getRoom();

        if (result.hasErrors()) {
            prepareSeatFormModel(model, room, isNew != null && isNew ? seat : null, isNew == null ? seat : null);
            return "admin/staff/room-seats";
        }

        String rowName = seat.getRowName().trim().toUpperCase();
        Integer seatNumber = seat.getSeatNumber();

        boolean duplicate = seatRepository.findByRoomId(room.getId()).stream()
                .anyMatch(s -> s.getRowName().equalsIgnoreCase(rowName)
                        && s.getSeatNumber().equals(seatNumber)
                        && (seat.getId() == null || !s.getId().equals(seat.getId())));

        if (duplicate) {
            result.rejectValue("rowName", "", "Lỗi: Ghế hàng " + rowName + " số " + seatNumber + " đã tồn tại trong phòng này!");
            result.rejectValue("seatNumber", "", "");
            prepareSeatFormModel(model, room, isNew != null && isNew ? seat : null, isNew == null ? seat : null);
            return "admin/staff/room-seats";
        }

        seat.setRowName(rowName);
        if (seat.getId() == null) {
            seat.setActive(true);
        }

        seatRepository.save(seat);

        // === SỬA LỖI cinema_id null ===
        long activeSeats = seatRepository.findByRoomId(room.getId()).stream()
                .filter(Seat::getActive)
                .count();

        Room roomToUpdate = roomRepository.findById(room.getId())
                .orElseThrow(() -> new IllegalArgumentException("Phòng không tồn tại"));
        roomToUpdate.setCapacity((int) activeSeats);
        roomRepository.save(roomToUpdate);
        // ==============================

        redirectAttributes.addFlashAttribute("message",
                seat.getId() == null ? "Thêm ghế thành công!" : "Cập nhật ghế thành công!");

        return "redirect:/admin/staff/rooms/seats/" + room.getId();
    }

    // ====================== XÓA GHẾ (hard delete - xóa hoàn toàn) ======================
    @GetMapping("/rooms/seats/delete/{seatId}")
    public String deleteSeatFromPage(@PathVariable Integer seatId, RedirectAttributes redirectAttributes) {
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new IllegalArgumentException("Ghế không tồn tại"));

        Room room = seat.getRoom();

        // XÓA HOÀN TOÀN ghế khỏi database
        seatRepository.delete(seat);

        // Cập nhật lại capacity của phòng (đếm số ghế còn lại)
        long remainingActiveSeats = seatRepository.findByRoomId(room.getId()).size(); // vì giờ không còn ghế inactive

        Room roomToUpdate = roomRepository.findById(room.getId())
                .orElseThrow(() -> new IllegalArgumentException("Phòng không tồn tại"));
        roomToUpdate.setCapacity((int) remainingActiveSeats);
        roomRepository.save(roomToUpdate);

        redirectAttributes.addFlashAttribute("message", "Đã xóa ghế vĩnh viễn!");

        return "redirect:/admin/staff/rooms/seats/" + room.getId();
    }

    // Helper để tránh lặp code khi có lỗi
    private void prepareSeatFormModel(Model model, Room room, Seat newSeat, Seat editSeat) {
        List<Seat> seats = seatRepository.findByRoomIdOrderByRowNameAscSeatNumberAsc(room.getId());

        long regularCount = seats.stream()
                .filter(s -> s.getSeatType() != null && "Thường".equals(s.getSeatType().getName()))
                .count();
        long vipCount = seats.size() - regularCount;

        model.addAttribute("room", room);
        model.addAttribute("seats", seats);
        model.addAttribute("regularCount", regularCount);
        model.addAttribute("vipCount", vipCount);
        model.addAttribute("seatTypes", seatTypeRepository.findAll());

        if (newSeat != null) {
            model.addAttribute("newSeat", newSeat);
            model.addAttribute("showAddForm", true);
        }
        if (editSeat != null) {
            model.addAttribute("editSeat", editSeat);
            model.addAttribute("showEditForm", true);
        }
    }

    // Giữ nguyên method updateSeatType cũ nếu bạn còn dùng đổi nhanh loại ghế
    @PostMapping("/rooms/seats/update/{seatId}")
    public String updateSeatType(@PathVariable Integer seatId,
                                 @RequestParam String newType,
                                 RedirectAttributes redirectAttributes) {
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new IllegalArgumentException("Ghế không tồn tại"));

        String typeName = "VIP".equals(newType) ? "VIP" : "Thường";
        SeatType newSeatType = seatTypeRepository.findByName(typeName);

        if (newSeatType == null) {
            redirectAttributes.addFlashAttribute("message", "Lỗi: Không tìm thấy loại ghế " + typeName);
        } else {
            seat.setSeatType(newSeatType);
            seatRepository.save(seat);
            redirectAttributes.addFlashAttribute("message", "Chuyển loại ghế thành công!");
        }

        return "redirect:/admin/staff/rooms/seats/" + seat.getRoom().getId();
    }
    @PostMapping("/rooms/seats/add-batch")
    @ResponseBody
    public Map<String, Object> addBatchSeats(
            @RequestBody Map<String, Object> request,
            RedirectAttributes redirectAttributes) {

        Map<String, Object> response = new HashMap<>();
        try {
            Integer roomId = Integer.valueOf(request.get("roomId").toString());
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> seatList = (List<Map<String, Object>>) request.get("seats");

            Room room = roomRepository.findById(roomId)
                    .orElseThrow(() -> new IllegalArgumentException("Phòng không tồn tại"));

            SeatType regularType = seatTypeRepository.findByName("Thường");
            SeatType vipType = seatTypeRepository.findByName("VIP");

            if (regularType == null || vipType == null) {
                throw new RuntimeException("Không tìm thấy loại ghế Thường hoặc VIP trong hệ thống!");
            }

            List<Seat> newSeats = new ArrayList<>();
            int addedCount = 0;

            for (Map<String, Object> s : seatList) {
                String rowName = ((String) s.get("rowName")).toUpperCase();
                Integer seatNumber = Integer.valueOf(s.get("seatNumber").toString());
                String typeName = (String) s.get("type");

                // Kiểm tra trùng lặp
                boolean exists = seatRepository.existsByRoomAndRowNameAndSeatNumber(room, rowName, seatNumber);
                if (exists) {
                    continue; // Bỏ qua nếu đã có
                }

                Seat seat = new Seat();
                seat.setRoom(room);
                seat.setRowName(rowName);
                seat.setSeatNumber(seatNumber);
                seat.setSeatType("VIP".equals(typeName) ? vipType : regularType);
                seat.setActive(true);

                newSeats.add(seat);
                addedCount++;
            }

            if (!newSeats.isEmpty()) {
                seatRepository.saveAll(newSeats);

                // Cập nhật lại capacity của phòng
                long totalActiveSeats = seatRepository.countByRoomIdAndActiveTrue(room.getId());
                room.setCapacity((int) totalActiveSeats);
                roomRepository.save(room);
            }

            response.put("success", true);
            response.put("count", addedCount);
            response.put("message", "Đã thêm thành công " + addedCount + " ghế mới!");

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Lỗi: " + e.getMessage());
        }

        return response;
    }
    @GetMapping("/rooms/seats/{roomId}/add")
    public String showAddSeatInPage(@PathVariable Integer roomId, Model model) {

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Phòng không tồn tại"));

        List<Seat> seats = seatRepository.findByRoomIdOrderByRowNameAscSeatNumberAsc(roomId);

        long regularCount = seats.stream()
                .filter(s -> s.getSeatType() != null && "Thường".equals(s.getSeatType().getName()))
                .count();
        long vipCount = seats.size() - regularCount;

        Seat newSeat = new Seat();
        newSeat.setRoom(room);
        newSeat.setActive(true);

        model.addAttribute("room", room);
        model.addAttribute("seats", seats);
        model.addAttribute("regularCount", regularCount);
        model.addAttribute("vipCount", vipCount);
        model.addAttribute("seatTypes", seatTypeRepository.findAll());

        model.addAttribute("newSeat", newSeat);
        model.addAttribute("showAddForm", true);

        return "admin/staff/room-seats";
    }


}