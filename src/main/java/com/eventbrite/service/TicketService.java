package com.eventbrite.service;

import com.eventbrite.dto.TicketDTO;
import com.eventbrite.entity.Ticket;
import com.eventbrite.exception.ResourceNotFoundException;
import com.eventbrite.exception.UnauthorizedException;
import com.eventbrite.repository.TicketRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public TicketDTO getTicketById(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
        return convertToDTO(ticket);
    }

    @Transactional
    public TicketDTO deactivateTicket(Long id) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + id));
        if (ticket.getEvent() == null || ticket.getEvent().getOrganizer() == null
                || ticket.getEvent().getOrganizer().getUser() == null) {
            throw new ResourceNotFoundException("Ticket organizer information not found");
        }
        ensureAdminOrOrganizerOwner(ticket.getEvent().getOrganizer().getUser().getEmail());
        ticket.setActive(false);
        return convertToDTO(ticketRepository.save(ticket));
    }

    private TicketDTO convertToDTO(Ticket ticket) {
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

    private void ensureAdminOrOrganizerOwner(String ownerEmail) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!isAdmin && !authentication.getName().equals(ownerEmail)) {
            throw new UnauthorizedException("You are not allowed to manage this ticket");
        }
    }
}
