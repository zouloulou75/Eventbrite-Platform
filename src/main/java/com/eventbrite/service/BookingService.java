package com.eventbrite.service;

import com.eventbrite.dto.BookingCreateRequest;
import com.eventbrite.dto.BookingDTO;
import com.eventbrite.dto.BookingStatsDTO;
import com.eventbrite.dto.EventDTO;
import com.eventbrite.dto.PaymentDTO;
import com.eventbrite.dto.TicketDTO;
import com.eventbrite.dto.UserDTO;
import com.eventbrite.entity.Booking;
import com.eventbrite.entity.Event;
import com.eventbrite.entity.Payment;
import com.eventbrite.entity.Ticket;
import com.eventbrite.entity.User;
import com.eventbrite.exception.BadRequestException;
import com.eventbrite.exception.InsufficientTicketsException;
import com.eventbrite.exception.ResourceNotFoundException;
import com.eventbrite.exception.UnauthorizedException;
import com.eventbrite.repository.BookingRepository;
import com.eventbrite.repository.EventRepository;
import com.eventbrite.repository.PaymentRepository;
import com.eventbrite.repository.TicketRepository;
import com.eventbrite.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;

    public BookingService(
            BookingRepository bookingRepository,
            TicketRepository ticketRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            EventRepository eventRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.ticketRepository = ticketRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
    }

    @Transactional(readOnly = true)
    public Page<BookingDTO> getMyBookings(int page, int size) {
        User currentUser = getCurrentUser();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "bookingDate"));
        return bookingRepository.findByUserId(currentUser.getId(), pageable).map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public BookingDTO getBookingById(Long id) {
        Booking booking = bookingRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
        ensureAdminOrOwnerOrOrganizer(booking);
        return convertToDTO(booking);
    }

    @Transactional(readOnly = true)
    public BookingDTO getBookingByReference(String reference) {
        Booking booking = bookingRepository.findByBookingReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with reference: " + reference));
        ensureAdminOrOwnerOrOrganizer(booking);
        return convertToDTO(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingDTO> getBookingsByEvent(Long eventId) {
        List<Booking> bookings = bookingRepository.findByTicketEventId(eventId);
        if (bookings.isEmpty()) {
            return List.of();
        }
        ensureAdminOrOrganizerOwner(bookings.getFirst().getTicket().getEvent().getOrganizer().getUser().getEmail());
        return bookings.stream().map(this::convertToDTO).toList();
    }

    @Transactional
    public BookingDTO createBooking(BookingCreateRequest request) {
        User currentUser = getCurrentUser();
        Ticket ticket = ticketRepository.findByIdForUpdate(request.ticketId())
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + request.ticketId()));

        if (!ticket.isAvailable()) {
            throw new BadRequestException("Ticket is not currently available");
        }
        if (request.quantity() > ticket.getQuantityAvailable()) {
            throw new InsufficientTicketsException("Not enough tickets available");
        }
        if (ticket.getEvent().getStartDate().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Cannot book tickets for an event that already started");
        }

        BigDecimal totalPrice = ticket.getPrice().multiply(BigDecimal.valueOf(request.quantity()));
        Booking booking = Booking.builder()
                .user(currentUser)
                .ticket(ticket)
                .quantity(request.quantity())
                .totalPrice(totalPrice)
                .status("PENDING")
                .isCheckedIn(false)
                .build();
        ticket.incrementSold(request.quantity());
        ticketRepository.save(ticket);

        Booking savedBooking = bookingRepository.save(booking);

        Payment payment = Payment.builder()
                .booking(savedBooking)
                .amount(totalPrice)
                .paymentMethod(request.paymentMethod())
                .status("PENDING")
                .currency("TND")
                .build();
        savedBooking.setPayment(paymentRepository.save(payment));

        return convertToDTO(savedBooking);
    }

    @Transactional
    public BookingDTO confirmPayment(Long id) {
        Booking booking = bookingRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
        ensureAdminOrOwnerOrOrganizer(booking);
        if (!"PENDING".equals(booking.getStatus())) {
            throw new BadRequestException("Only pending bookings can be confirmed");
        }

        Payment payment = booking.getPayment();
        if (payment == null) {
            throw new BadRequestException("Payment not found for this booking");
        }

        boolean success = true;
        if (success) {
            payment.setStatus("COMPLETED");
            payment.setTransactionId("TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
            payment.setCompletedAt(LocalDateTime.now());
            booking.setStatus("CONFIRMED");
            booking.setConfirmationDate(LocalDateTime.now());
            Ticket ticket = ticketRepository.findByIdForUpdate(booking.getTicket().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
            ticket.incrementSold(booking.getQuantity());
            ticketRepository.save(ticket);
        } else {
            payment.setStatus("FAILED");
            payment.setFailureReason("Simulated payment failure");
            payment.setCompletedAt(LocalDateTime.now());
            booking.setStatus("CANCELLED");
            booking.setCancellationDate(LocalDateTime.now());
            booking.setCancellationReason("Payment failed");
        }
        paymentRepository.save(payment);
        return convertToDTO(bookingRepository.save(booking));
    }

    @Transactional
    public BookingDTO cancelBooking(Long id, String reason) {
        Booking booking = bookingRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
        ensureAdminOrOwnerOrOrganizer(booking);
        String previousStatus = booking.getStatus();

        Event event = booking.getTicket().getEvent();
        if (!event.getStartDate().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Cannot cancel a booking for a started event");
        }
        if ("CANCELLED".equals(booking.getStatus())) {
            throw new BadRequestException("Booking is already cancelled");
        }

        booking.setStatus("CANCELLED");
        booking.setCancellationDate(LocalDateTime.now());
        booking.setCancellationReason(reason);

        if ("CONFIRMED".equals(previousStatus) && booking.getPayment() != null) {
            Payment payment = booking.getPayment();
            payment.setStatus("REFUNDED");
            payment.setCompletedAt(LocalDateTime.now());
            paymentRepository.save(payment);
        }

        if ("CONFIRMED".equals(previousStatus)) {
            Ticket ticket = ticketRepository.findByIdForUpdate(booking.getTicket().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
            ticket.setQuantitySold(Math.max(0, ticket.getQuantitySold() - booking.getQuantity()));
            ticket.setQuantityAvailable(ticket.getQuantityTotal() - ticket.getQuantitySold());
            ticketRepository.save(ticket);
        }

        return convertToDTO(bookingRepository.save(booking));
    }

    @Transactional
    public BookingDTO checkInByQRCode(String qrCode) {
        Booking booking = bookingRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found for QR code"));
        ensureAdminOrOrganizerOwner(getOrganizerEmail(booking));
        if (!"CONFIRMED".equals(booking.getStatus())) {
            throw new BadRequestException("Only confirmed bookings can be checked in");
        }
        if (booking.isCheckedIn()) {
            throw new BadRequestException("Booking already checked in");
        }
        booking.setCheckedIn(true);
        booking.setCheckInDate(LocalDateTime.now());
        return convertToDTO(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public BookingDTO verifyQRCode(String qrCode) {
        Booking booking = bookingRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found for QR code"));
        ensureAdminOrOwnerOrOrganizer(booking);
        return convertToDTO(booking);
    }

    private String getOrganizerEmail(Booking booking) {
        if (booking == null || booking.getTicket() == null || booking.getTicket().getEvent() == null
                || booking.getTicket().getEvent().getOrganizer() == null
                || booking.getTicket().getEvent().getOrganizer().getUser() == null) {
            throw new ResourceNotFoundException("Organizer information not found");
        }
        return booking.getTicket().getEvent().getOrganizer().getUser().getEmail();
    }

    @Transactional(readOnly = true)
    public BookingStatsDTO getBookingStats(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
        ensureAdminOrOrganizerOwner(event.getOrganizer().getUser().getEmail());
        Long totalConfirmed = bookingRepository.countConfirmedByEventId(eventId);
        BigDecimal totalRevenue = bookingRepository.getTotalRevenueByEventId(eventId);
        return new BookingStatsDTO(totalConfirmed, totalRevenue);
    }

    private BookingDTO convertToDTO(Booking booking) {
        User user = booking.getUser();
        Ticket ticket = booking.getTicket();
        Event event = ticket.getEvent();
        UserDTO userDTO = new UserDTO(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.isEnabled(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getRoles().stream().map(role -> role.getName().name()).collect(java.util.stream.Collectors.toSet()),
                null
        );
        TicketDTO ticketDTO = new TicketDTO(
                ticket.getId(),
                ticket.getName(),
                ticket.getDescription(),
                ticket.getPrice(),
                ticket.getQuantityTotal(),
                ticket.getQuantitySold(),
                ticket.getQuantityAvailable(),
                ticket.getSaleStartDate(),
                ticket.getSaleEndDate(),
                ticket.isActive(),
                ticket.isAvailable()
        );
        EventDTO eventDTO = new EventDTO(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getLocation(),
                event.getAddress(),
                event.getCity(),
                event.getStartDate(),
                event.getEndDate(),
                event.getCategory(),
                event.getStatus(),
                event.getImageUrl(),
                event.getMaxCapacity(),
                event.isPublic(),
                event.getCreatedAt(),
                event.getUpdatedAt(),
                null,
                java.util.Set.of(),
                null,
                null
        );
        PaymentDTO paymentDTO = null;
        if (booking.getPayment() != null) {
            Payment payment = booking.getPayment();
            paymentDTO = new PaymentDTO(
                    payment.getId(),
                    payment.getAmount(),
                    payment.getCurrency(),
                    payment.getPaymentMethod(),
                    payment.getStatus(),
                    payment.getTransactionId(),
                    payment.getCreatedAt(),
                    payment.getCompletedAt()
            );
        }
        return new BookingDTO(
                booking.getId(),
                booking.getBookingReference(),
                userDTO,
                ticketDTO,
                eventDTO,
                booking.getQuantity(),
                booking.getTotalPrice(),
                booking.getStatus(),
                booking.getBookingDate(),
                booking.getQrCode(),
                booking.isCheckedIn(),
                booking.getConfirmationDate(),
                booking.getCancellationDate(),
                booking.getCancellationReason(),
                booking.getCheckInDate(),
                paymentDTO
        );
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private void ensureAdminOrOwnerOrOrganizer(Booking booking) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        boolean isOwner = booking.getUser().getEmail().equals(authentication.getName());
        boolean isOrganizer = booking.getTicket().getEvent().getOrganizer().getUser().getEmail().equals(authentication.getName());
        if (!isAdmin && !isOwner && !isOrganizer) {
            throw new UnauthorizedException("You are not allowed to access this booking");
        }
    }

    private void ensureAdminOrOrganizerOwner(String ownerEmail) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!isAdmin && !authentication.getName().equals(ownerEmail)) {
            throw new UnauthorizedException("You are not allowed to manage this event bookings");
        }
    }
}
