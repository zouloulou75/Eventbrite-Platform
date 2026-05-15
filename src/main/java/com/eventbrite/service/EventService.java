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
import com.eventbrite.exception.ResourceNotFoundException;
import com.eventbrite.exception.UnauthorizedException;
import com.eventbrite.repository.EventRepository;
import com.eventbrite.repository.OrganizerRepository;
import com.eventbrite.repository.TicketRepository;
import com.eventbrite.repository.UserRepository;
import java.util.Comparator;
import java.util.HashSet;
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
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, request.sortBy()));
        Page<Event> events;
        boolean onlyPriceFilter = request.minPrice() != null || request.maxPrice() != null;
        boolean noOtherFilters = request.keyword() == null
                && request.category() == null
                && request.city() == null
                && request.startDateFrom() == null
                && request.startDateTo() == null
                && request.status() == null
                && request.isPublic() == null;

        if (onlyPriceFilter && noOtherFilters) {
            events = eventRepository.findByTicketPriceRange(request.minPrice(), request.maxPrice(), pageable);
        } else {
            events = eventRepository.findWithFilters(
                    request.keyword(),
                    request.category(),
                    request.city(),
                    request.startDateFrom(),
                    request.startDateTo(),
                    request.status(),
                    request.isPublic(),
                    pageable
            );
            if (onlyPriceFilter) {
                var filtered = events.getContent().stream()
                        .filter(event -> event.getTickets().stream().anyMatch(ticket ->
                                (request.minPrice() == null || ticket.getPrice().compareTo(request.minPrice()) >= 0)
                                        && (request.maxPrice() == null || ticket.getPrice().compareTo(request.maxPrice()) <= 0)))
                        .sorted(resolveComparator(request.sortBy(), direction))
                        .toList();
                return new PageImpl<>(filtered.stream().map(this::convertToDTO).toList(), pageable, filtered.size());
            }
        }
        return events.map(this::convertToDTO);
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

        event.getTickets().clear();
        request.tickets().forEach(ticketRequest -> event.getTickets().add(buildTicket(ticketRequest, event)));

        return convertToDTO(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + id));
        event.setStatus("CANCELLED");
        eventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public Page<EventDTO> getUpcomingEvents(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "startDate"));
        return eventRepository.findUpcomingEvents(java.time.LocalDateTime.now(), pageable).map(this::convertToDTO);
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

    private Comparator<Event> resolveComparator(String sortBy, Sort.Direction direction) {
        Comparator<Event> comparator = switch (sortBy) {
            case "title" -> Comparator.comparing(Event::getTitle, Comparator.nullsLast(String::compareToIgnoreCase));
            case "city" -> Comparator.comparing(Event::getCity, Comparator.nullsLast(String::compareToIgnoreCase));
            case "createdAt" -> Comparator.comparing(Event::getCreatedAt, Comparator.nullsLast(java.time.LocalDateTime::compareTo));
            default -> Comparator.comparing(Event::getStartDate, Comparator.nullsLast(java.time.LocalDateTime::compareTo));
        };
        return direction.isDescending() ? comparator.reversed() : comparator;
    }
}
