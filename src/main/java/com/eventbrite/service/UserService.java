package com.eventbrite.service;

import com.eventbrite.dto.OrganizerDTO;
import com.eventbrite.dto.UserDTO;
import com.eventbrite.entity.Organizer;
import com.eventbrite.entity.User;
import com.eventbrite.exception.BadRequestException;
import com.eventbrite.exception.ResourceNotFoundException;
import com.eventbrite.exception.UnauthorizedException;
import com.eventbrite.repository.UserRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<UserDTO> getAllUsers() {
        ensureAdmin();
        return userRepository.findAll().stream().map(this::convertToDTO).toList();
    }

    @Transactional(readOnly = true)
    public UserDTO getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        ensureAdminOrSelf(user.getEmail());
        return convertToDTO(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        ensureAdmin();
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        if (!user.getBookings().isEmpty()) {
            throw new BadRequestException("Cannot delete user with existing bookings");
        }
        userRepository.delete(user);
    }

    private UserDTO convertToDTO(User user) {
        OrganizerDTO organizerDTO = null;
        Organizer organizer = user.getOrganizer();
        if (organizer != null) {
            organizerDTO = new OrganizerDTO(
                    organizer.getId(),
                    organizer.getOrganizationName(),
                    organizer.getDescription(),
                    organizer.getWebsite(),
                    organizer.isVerified()
            );
        }
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
        return new UserDTO(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.isEnabled(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                roles,
                organizerDTO
        );
    }

    private void ensureAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!isAdmin) {
            throw new UnauthorizedException("You are not allowed to perform this action");
        }
    }

    private void ensureAdminOrSelf(String email) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!isAdmin && !authentication.getName().equals(email)) {
            throw new UnauthorizedException("You are not allowed to access this user");
        }
    }
}
