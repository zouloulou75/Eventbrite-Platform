package com.eventbrite.service;

import com.eventbrite.dto.AuthResponse;
import com.eventbrite.dto.LoginRequest;
import com.eventbrite.dto.RegisterRequest;
import com.eventbrite.entity.Organizer;
import com.eventbrite.entity.Role;
import com.eventbrite.entity.Role.RoleName;
import com.eventbrite.entity.User;
import com.eventbrite.exception.BadRequestException;
import com.eventbrite.repository.OrganizerRepository;
import com.eventbrite.repository.RoleRepository;
import com.eventbrite.repository.UserRepository;
import com.eventbrite.security.JwtTokenProvider;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final OrganizerRepository organizerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            OrganizerRepository organizerRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtTokenProvider jwtTokenProvider
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.organizerRepository = organizerRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request == null) {
            throw new BadRequestException("Request cannot be null");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("Email already exists");
        }

        Role role = roleRepository.findByName(request.organizer() ? RoleName.ROLE_ORGANIZER : RoleName.ROLE_PARTICIPANT)
                .orElseThrow(() -> new BadRequestException("Required role not found"));

        Set<Role> roles = new HashSet<>();
        roles.add(role);
        User user = User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .phone(request.phone())
                .roles(roles)
                .enabled(true)
                .build();
        User savedUser = userRepository.save(user);

        if (request.organizer()) {
            if (request.organizationName() == null || request.organizationName().isBlank()) {
                throw new BadRequestException("Organization name is required for organizers");
            }
            Organizer organizer = Organizer.builder()
                    .user(savedUser)
                    .organizationName(request.organizationName())
                    .verified(false)
                    .build();
            organizerRepository.save(organizer);
            savedUser.setOrganizer(organizer);
            userRepository.save(savedUser);
        }

        return buildAuthResponse(savedUser);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        if (request == null) {
            throw new BadRequestException("Request cannot be null");
        }
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        return generateAuthResponse(authentication);
    }

    private AuthResponse buildAuthResponse(User user) {
        List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getName().name()))
                .toList();
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, authorities
        );

        return new AuthResponse(
                jwtTokenProvider.generateAccessToken(authentication),
                jwtTokenProvider.generateRefreshToken(authentication),
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRoles().stream().map(role -> role.getName().name()).collect(java.util.stream.Collectors.toSet())
        );
    }

    private AuthResponse generateAuthResponse(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new BadRequestException("Authenticated user not found"));
        return buildAuthResponse(user);
    }
}
