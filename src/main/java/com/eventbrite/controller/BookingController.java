package com.eventbrite.controller;

import com.eventbrite.dto.ApiResponse;
import com.eventbrite.dto.BookingCreateRequest;
import com.eventbrite.dto.BookingDTO;
import com.eventbrite.dto.BookingStatsDTO;
import com.eventbrite.service.BookingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/my-bookings")
    public ResponseEntity<ApiResponse<Page<BookingDTO>>> getMyBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Bookings fetched successfully", bookingService.getMyBookings(page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookingDTO>> getBookingById(@PathVariable Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Booking fetched successfully", bookingService.getBookingById(id)));
    }

    @GetMapping("/reference/{reference}")
    public ResponseEntity<ApiResponse<BookingDTO>> getBookingByReference(@PathVariable String reference) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Booking fetched successfully", bookingService.getBookingByReference(reference)));
    }

    @GetMapping("/event/{eventId}")
    public ResponseEntity<ApiResponse<List<BookingDTO>>> getBookingsByEvent(@PathVariable Long eventId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Event bookings fetched successfully", bookingService.getBookingsByEvent(eventId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BookingDTO>> createBooking(@Valid @RequestBody BookingCreateRequest request) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Booking created successfully", bookingService.createBooking(request)));
    }

    @PostMapping("/{id}/confirm-payment")
    public ResponseEntity<ApiResponse<BookingDTO>> confirmPayment(@PathVariable Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Payment processed successfully", bookingService.confirmPayment(id)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<BookingDTO>> cancelBooking(@PathVariable Long id, @RequestParam String reason) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Booking cancelled successfully", bookingService.cancelBooking(id, reason)));
    }

    @PostMapping("/check-in")
    public ResponseEntity<ApiResponse<BookingDTO>> checkIn(@RequestParam String qrCode) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Check-in successful", bookingService.checkInByQRCode(qrCode)));
    }

    @GetMapping("/verify-qr")
    public ResponseEntity<ApiResponse<BookingDTO>> verifyQr(@RequestParam String qrCode) {
        return ResponseEntity.ok(new ApiResponse<>(true, "QR code verified successfully", bookingService.verifyQRCode(qrCode)));
    }

    @GetMapping("/event/{eventId}/stats")
    public ResponseEntity<ApiResponse<BookingStatsDTO>> getBookingStats(@PathVariable Long eventId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Booking stats fetched successfully", bookingService.getBookingStats(eventId)));
    }
}
