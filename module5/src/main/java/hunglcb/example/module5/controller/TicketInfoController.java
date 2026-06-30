package hunglcb.example.module5.controller;

import hunglcb.example.module5.dto.response.TicketInfoDTO;
import hunglcb.example.module5.service.impl.TicketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class TicketInfoController {
    @Autowired
    private TicketService ticketInfoService;

    @GetMapping("/staff/ticket-info/{bookingId}")
    public String getTicketInfo(@PathVariable Integer bookingId, Model model) {

        TicketInfoDTO info = ticketInfoService.getTicketInfo(bookingId);
        System.out.println("Poster URL = " + info.getPosterUrl());

        model.addAttribute("info", info);
        return "staff/ticket-info";
    }

    @PostMapping("/staff/ticket-info/{bookingId}/print")
    @ResponseBody
    public ResponseEntity<?> printAllTickets(@PathVariable Integer bookingId) {

        ticketInfoService.printAllTicketsByBooking(bookingId);

        return ResponseEntity.ok(Map.of(
                "message", "In toàn bộ vé thành công"
        ));
    }
}
