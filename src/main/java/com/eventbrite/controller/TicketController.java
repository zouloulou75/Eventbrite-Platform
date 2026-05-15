package com.eventbrite.controller;

import com.eventbrite.dto.ApiResponse;
import com.eventbrite.dto.TicketDTO;
import com.eventbrite.service.TicketService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
@Tag(name = "Tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TicketDTO>> getTicketById(@PathVariable Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Ticket fetched successfully", ticketService.getTicketById(id)));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<TicketDTO>> deactivateTicket(@PathVariable Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Ticket deactivated successfully", ticketService.deactivateTicket(id)));
    }
}
