package com.eventbrite.controller;

import com.eventbrite.dto.ApiResponse;
import com.eventbrite.dto.EventCreateRequest;
import com.eventbrite.dto.EventDTO;
import com.eventbrite.dto.EventFilterRequest;
import com.eventbrite.service.EventService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
@Tag(name = "Events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<EventDTO>>> getAllEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Events fetched successfully", eventService.getAllEvents(page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EventDTO>> getEventById(@PathVariable Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Event fetched successfully", eventService.getEventById(id)));
    }

    @PostMapping("/filter")
    public ResponseEntity<ApiResponse<Page<EventDTO>>> filterEvents(
            @RequestBody EventFilterRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Events filtered successfully", eventService.filterEvents(request, page, size)));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<EventDTO>>> getMyEvents() {
        return ResponseEntity.ok(new ApiResponse<>(true, "My events fetched successfully", eventService.getMyEvents()));
    }

    @GetMapping("/upcoming")
    public ResponseEntity<ApiResponse<Page<EventDTO>>> getUpcomingEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Upcoming events fetched successfully", eventService.getUpcomingEvents(page, size)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EventDTO>> createEvent(@Valid @RequestBody EventCreateRequest request) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Event created successfully", eventService.createEvent(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<EventDTO>> updateEvent(@PathVariable Long id, @Valid @RequestBody EventCreateRequest request) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Event updated successfully", eventService.updateEvent(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteEvent(@PathVariable Long id) {
        eventService.deleteEvent(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Event cancelled successfully", null));
    }
}
