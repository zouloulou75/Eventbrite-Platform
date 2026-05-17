package com.eventbrite.service;

import com.eventbrite.dto.EventCreateRequest;
import com.eventbrite.dto.EventDTO;
import com.eventbrite.dto.EventFilterRequest;
import com.eventbrite.dto.OrganizerDTO;
import com.eventbrite.dto.TicketCreateRequest;
import com.eventbrite.dto.TicketDTO;
import com.eventbrite.entity.Event;
import com.eventbrite.entity.Organizer;
import com.eventbrite.entity.Ticket;
import com.eventbrite.entity.User;
import com.eventbrite.exception.BadRequestException;
import com.eventbrite.exception.ResourceNotFoundException;
import com.eventbrite.exception.UnauthorizedException;
import com.eventbrite.repository.EventRepository;
import com.eventbrite.repository.OrganizerRepository;
import com.eventbrite.repository.TicketRepository;
import com.eventbrite.repository.UserRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final OrganizerRepository organizerRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;

    public EventService(
            EventRepository eventRepository,
            OrganizerRepository organizerRepository,
            TicketRepository ticketRepository,
            UserRepository userRepository
    ) {
        this.eventRepository = eventRepository;
        this.organizerRepository = organizerRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<EventDTO> getAllEvents(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "startDate"));
        return eventRepository.findByStatusAndIsPublicTrue("PUBLISHED", pageable).map(this::convertToDTO);
    }

    @Transactional(readOnly = true)
    public EventDTO getEventById(Long id) {
        Event event = eventRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        return convertToDTO(event);
    }

    @Transactional(readOnly = true)
    public Page<EventDTO> filterEvents(EventFilterRequest request, int page, int size) {
        Sort.Direction direction = Sort.Direction.fromOptionalString(request.sortDirection()).orElse(Sort.Direction.ASC);
        String sortBy = request.sortBy();
        boolean sortByPrice = "price".equalsIgnoreCase(sortBy);
        String keyword = normalizeFilterValue(request.keyword());
        String category = normalizeFilterValue(request.category());
        String city = normalizeFilterValue(request.city());
        String status = normalizeFilterValue(request.status());

        Pageable pageable;
        if (sortByPrice) {
            pageable = PageRequest.of(page, size, Sort.by(direction, "id"));
        } else {
            pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        }

        Page<Long> idPage = eventRepository.findEventIdsWithFilters(
                keyword,
                category,
                city,
                request.startDateFrom(),
                request.startDateTo(),
                status,
                request.isPublic(),
                request.minPrice(),
                request.maxPrice(),
                pageable
        );

        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }

        List<Event> events = eventRepository.findWithDetailsByIds(idPage.getContent());

        if (sortByPrice) {
            events.sort((e1, e2) -> {
                BigDecimal p1 = e1.getTickets().stream()
                        .map(Ticket::getPrice)
                        .min(BigDecimal::compareTo)
                        .orElse(BigDecimal.ZERO);
                BigDecimal p2 = e2.getTickets().stream()
                        .map(Ticket::getPrice)
                        .min(BigDecimal::compareTo)
                        .orElse(BigDecimal.ZERO);
                return direction.isAscending() ? p1.compareTo(p2) : p2.compareTo(p1);
            });
        }

        List<EventDTO> dtos = events.stream().map(this::convertToDTO).toList();
        return new PageImpl<>(dtos, pageable, idPage.getTotalElements());
    }

    @Transactional
    public EventDTO createEvent(EventCreateRequest request) {
        User currentUser = getCurrentUser();
        Organizer organizer = organizerRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new UnauthorizedException("Only organizers can create events"));

        Event event = Event.builder()
                .title(request.title())
                .description(request.description())
                .location(request.location())
                .address(request.address())
                .city(request.city())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .category(request.category())
                .imageUrl(request.imageUrl())
                .maxCapacity(request.maxCapacity())
                .isPublic(request.isPublic() == null || request.isPublic())
                .status("DRAFT")
                .organizer(organizer)
                .tickets(new HashSet<>())
                .build();

        request.tickets().forEach(ticketRequest -> event.getTickets().add(buildTicket(ticketRequest, event)));
        Event savedEvent = eventRepository.save(event);
        return convertToDTO(savedEvent);
    }

    @Transactional
    public EventDTO updateEvent(Long id, EventCreateRequest request) {
        Event event = eventRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        if ("CANCELLED".equals(event.getStatus())) {
            throw new BadRequestException("Cannot update a cancelled event");
        }
        ensureAdminOrOrganizerOwner(event.getOrganizer().getUser().getEmail());

        event.setTitle(request.title());
        event.setDescription(request.description());
        event.setLocation(request.location());
        event.setAddress(request.address());
        event.setCity(request.city());
        event.setStartDate(request.startDate());
        event.setEndDate(request.endDate());
        event.setCategory(request.category());
        event.setImageUrl(request.imageUrl());
        event.setMaxCapacity(request.maxCapacity());
        event.setPublic(request.isPublic() == null || request.isPublic());

        syncTickets(event, request.tickets());

        return convertToDTO(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = eventRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        ensureAdminOrOrganizerOwner(event.getOrganizer().getUser().getEmail());
        if ("CANCELLED".equals(event.getStatus())) {
            throw new BadRequestException("Event is already cancelled");
        }
        event.setStatus("CANCELLED");
        eventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public List<EventDTO> getMyEvents() {
        User currentUser = getCurrentUser();
        Organizer organizer = organizerRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new UnauthorizedException("Only organizers can view their events"));
        return eventRepository.findByOrganizerId(organizer.getId())
                .stream()
                .sorted((e1, e2) -> e2.getStartDate().compareTo(e1.getStartDate()))
                .map(this::convertToDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<EventDTO> getUpcomingEvents(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "startDate"));
        Page<Long> idPage = eventRepository.findUpcomingEventIds(java.time.LocalDateTime.now(), pageable);
        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }
        List<Event> events = eventRepository.findWithDetailsByIds(idPage.getContent());
        List<EventDTO> dtos = events.stream().map(this::convertToDTO).toList();
        return new PageImpl<>(dtos, pageable, idPage.getTotalElements());
    }

    private EventDTO convertToDTO(Event event) {
        Set<TicketDTO> ticketDTOs = event.getTickets().stream().map(this::convertToTicketDTO).collect(java.util.stream.Collectors.toSet());
        int totalSold = event.getId() == null
                ? event.getTickets().stream().mapToInt(ticket -> ticket.getQuantitySold() == null ? 0 : ticket.getQuantitySold()).sum()
                : ticketRepository.getTotalSoldByEventId(event.getId());
        int totalAvailable = event.getId() == null
                ? event.getTickets().stream().mapToInt(ticket -> ticket.getQuantityAvailable() == null ? 0 : ticket.getQuantityAvailable()).sum()
                : ticketRepository.getTotalAvailableByEventId(event.getId());
        Organizer organizer = event.getOrganizer();
        OrganizerDTO organizerDTO = new OrganizerDTO(
                organizer.getId(),
                organizer.getOrganizationName(),
                organizer.getDescription(),
                organizer.getWebsite(),
                organizer.isVerified()
        );
        return new EventDTO(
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
                organizerDTO,
                ticketDTOs,
                totalSold,
                totalAvailable
        );
    }

    private TicketDTO convertToTicketDTO(Ticket ticket) {
        return new TicketDTO(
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
    }

    private Ticket buildTicket(TicketCreateRequest request, Event event) {
        return Ticket.builder()
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .quantityTotal(request.quantityTotal())
                .quantitySold(0)
                .saleStartDate(request.saleStartDate())
                .saleEndDate(request.saleEndDate())
                .isActive(true)
                .event(event)
                .build();
    }

    private void syncTickets(Event event, Set<TicketCreateRequest> requests) {
        Map<Long, Ticket> existingTicketsById = new HashMap<>();
        for (Ticket ticket : event.getTickets()) {
            if (ticket.getId() != null) {
                existingTicketsById.put(ticket.getId(), ticket);
            }
        }

        Set<Long> requestedIds = new HashSet<>();
        for (TicketCreateRequest request : requests) {
            if (request.id() != null) {
                requestedIds.add(request.id());
            }

            Ticket existingTicket = request.id() == null ? null : existingTicketsById.get(request.id());
            if (existingTicket != null) {
                updateTicket(existingTicket, request);
                continue;
            }

            event.getTickets().add(buildTicket(request, event));
        }

        var iterator = event.getTickets().iterator();
        while (iterator.hasNext()) {
            Ticket ticket = iterator.next();
            if (ticket.getId() == null || requestedIds.contains(ticket.getId())) {
                continue;
            }

            if (ticket.getBookings() != null && !ticket.getBookings().isEmpty()) {
                ticket.setActive(false);
                continue;
            }

            iterator.remove();
        }
    }

    private void updateTicket(Ticket ticket, TicketCreateRequest request) {
        ticket.setName(request.name());
        ticket.setDescription(request.description());
        ticket.setPrice(request.price());
        ticket.setQuantityTotal(request.quantityTotal());
        ticket.setSaleStartDate(request.saleStartDate());
        ticket.setSaleEndDate(request.saleEndDate());
    }

    private String normalizeFilterValue(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private void ensureAdminOrOrganizerOwner(String ownerEmail) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!isAdmin && !authentication.getName().equals(ownerEmail)) {
            throw new UnauthorizedException("You are not allowed to manage this event");
        }
    }


}
