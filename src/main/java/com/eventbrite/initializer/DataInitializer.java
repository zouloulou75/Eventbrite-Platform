package com.eventbrite.initializer;

import com.eventbrite.entity.*;
import com.eventbrite.entity.Role.RoleName;
import com.eventbrite.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final OrganizerRepository organizerRepository;
    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            OrganizerRepository organizerRepository,
            EventRepository eventRepository,
            TicketRepository ticketRepository,
            BookingRepository bookingRepository,
            PaymentRepository paymentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.organizerRepository = organizerRepository;
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // 1. Seed roles
        for (RoleName roleName : RoleName.values()) {
            if (roleRepository.findByName(roleName).isEmpty()) {
                roleRepository.save(Role.builder().name(roleName).build());
            }
        }

        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow();
        Role organizerRole = roleRepository.findByName(RoleName.ROLE_ORGANIZER).orElseThrow();
        Role participantRole = roleRepository.findByName(RoleName.ROLE_PARTICIPANT).orElseThrow();

        // Seed users if they don't exist (idempotent per email)
        User admin = userRepository.findByEmail("admin@eventbrite.com").orElse(null);
        User organizerUser = userRepository.findByEmail("organizer@eventbrite.com").orElse(null);
        User participant = userRepository.findByEmail("user@eventbrite.com").orElse(null);

        if (admin == null) {
            admin = userRepository.save(User.builder()
                    .email("admin@eventbrite.com")
                    .password(passwordEncoder.encode("admin123"))
                    .firstName("Admin")
                    .lastName("Platform")
                    .phone("+216 70 000 001")
                    .enabled(true)
                    .roles(new HashSet<>(Set.of(adminRole)))
                    .build());
        }

        if (organizerUser == null) {
            organizerUser = userRepository.save(User.builder()
                    .email("organizer@eventbrite.com")
                    .password(passwordEncoder.encode("organizer123"))
                    .firstName("Sofia")
                    .lastName("Ben Ammar")
                    .phone("+216 70 000 002")
                    .enabled(true)
                    .roles(new HashSet<>(Set.of(organizerRole)))
                    .build());
        }

        if (participant == null) {
            participant = userRepository.save(User.builder()
                    .email("user@eventbrite.com")
                    .password(passwordEncoder.encode("user123"))
                    .firstName("Karim")
                    .lastName("Haddad")
                    .phone("+216 70 000 003")
                    .enabled(true)
                    .roles(new HashSet<>(Set.of(participantRole)))
                    .build());
        }

        // 3. Organizer
        User organizerAccount = organizerUser;
        Organizer organizer = organizerRepository.findByUserId(organizerAccount.getId()).orElse(null);
        if (organizer == null) {
            organizer = organizerRepository.save(Organizer.builder()
                    .user(organizerAccount)
                    .organizationName("Tunisia Events")
                    .description("Agence événementielle basée à Tunis, spécialisée dans les concerts et conférences tech.")
                    .website("https://tunisia-events.tn")
                    .verified(true)
                    .build());
        }

        if (eventRepository.count() > 0 || ticketRepository.count() > 0 || bookingRepository.count() > 0
                || paymentRepository.count() > 0) {
            return;
        }

        // 4. Events with tickets
        LocalDateTime now = LocalDateTime.now();

        Event event1 = eventRepository.save(Event.builder()
                .title("Jazz Night sous les Étoiles")
                .description("Une soirée jazz exceptionnelle avec des artistes locaux et internationaux au coeur de la Médina de Tunis.")
                .location("Palais Ennejma Ezzahra")
                .address("Route de la Marsa")
                .city("Tunis")
                .startDate(now.plusDays(5))
                .endDate(now.plusDays(5).plusHours(4))
                .category("MUSIQUE")
                .status("PUBLISHED")
                .imageUrl("https://images.unsplash.com/photo-1514320291840-2e0a9bf2a9ae?auto=format&fit=crop&w=1200&q=80")
                .maxCapacity(200)
                .isPublic(true)
                .organizer(organizer)
                .tickets(new HashSet<>())
                .build());

        Ticket t1a = ticketRepository.save(Ticket.builder()
                .name("Standard")
                .description("Accès général")
                .price(new BigDecimal("45.00"))
                .quantityTotal(150)
                .saleStartDate(now.minusDays(10))
                .saleEndDate(now.plusDays(5))
                .event(event1)
                .build());
        Ticket t1b = ticketRepository.save(Ticket.builder()
                .name("VIP")
                .description("Accès privilégié + buffet")
                .price(new BigDecimal("120.00"))
                .quantityTotal(50)
                .saleStartDate(now.minusDays(10))
                .saleEndDate(now.plusDays(5))
                .event(event1)
                .build());

        Event event2 = eventRepository.save(Event.builder()
                .title("DevOps Summit Sfax")
                .description("Conférence annuelle sur les pratiques DevOps, CI/CD et cloud infrastructure. Ateliers pratiques inclus.")
                .location("Centre International des Conférences")
                .address("Route de l'Aéroport")
                .city("Sfax")
                .startDate(now.plusDays(12))
                .endDate(now.plusDays(12).plusHours(8))
                .category("TECHNOLOGIE")
                .status("PUBLISHED")
                .imageUrl("https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=1200&q=80")
                .maxCapacity(300)
                .isPublic(true)
                .organizer(organizer)
                .tickets(new HashSet<>())
                .build());

        Ticket t2a = ticketRepository.save(Ticket.builder()
                .name("Early Bird")
                .description("Tarif réduit limité")
                .price(new BigDecimal("60.00"))
                .quantityTotal(100)
                .saleStartDate(now.minusDays(15))
                .saleEndDate(now.plusDays(2))
                .event(event2)
                .build());
        Ticket t2b = ticketRepository.save(Ticket.builder()
                .name("Regular")
                .description("Accès conférence + workshops")
                .price(new BigDecimal("90.00"))
                .quantityTotal(200)
                .saleStartDate(now.minusDays(10))
                .saleEndDate(now.plusDays(10))
                .event(event2)
                .build());

        Event event3 = eventRepository.save(Event.builder()
                .title("Soirée Networking Tech")
                .description("Événement privé réservé aux membres de la communauté tech. Rencontres, échanges et pitchs.")
                .location("Coworking Space Cogite")
                .address("Rue du Lac")
                .city("Tunis")
                .startDate(now.plusDays(8))
                .endDate(now.plusDays(8).plusHours(3))
                .category("RESEAU")
                .status("DRAFT")
                .imageUrl("https://images.unsplash.com/photo-1515187029135-18ee286d815b?auto=format&fit=crop&w=1200&q=80")
                .maxCapacity(80)
                .isPublic(false)
                .organizer(organizer)
                .tickets(new HashSet<>())
                .build());

        Ticket t3a = ticketRepository.save(Ticket.builder()
                .name("Membre")
                .description("Accès membre communauté")
                .price(new BigDecimal("25.00"))
                .quantityTotal(80)
                .saleStartDate(now.minusDays(5))
                .saleEndDate(now.plusDays(8))
                .event(event3)
                .build());

        Event event4 = eventRepository.save(Event.builder()
                .title("AI & Data Science Bootcamp")
                .description("Bootcamp intensif de 2 jours sur le machine learning et le deep learning. Débutants acceptés.")
                .location("Université Centrale")
                .address("Avenue de la Liberté")
                .city("Sousse")
                .startDate(now.plusDays(20))
                .endDate(now.plusDays(21).plusHours(6))
                .category("FORMATION")
                .status("PUBLISHED")
                .imageUrl("https://images.unsplash.com/photo-1555949963-ff9fe0c870eb?auto=format&fit=crop&w=1200&q=80")
                .maxCapacity(50)
                .isPublic(true)
                .organizer(organizer)
                .tickets(new HashSet<>())
                .build());

        Ticket t4a = ticketRepository.save(Ticket.builder()
                .name(" Étudiant")
                .description("Tarif étudiant sur présentation de carte")
                .price(new BigDecimal("80.00"))
                .quantityTotal(20)
                .saleStartDate(now.minusDays(5))
                .saleEndDate(now.plusDays(18))
                .event(event4)
                .build());
        Ticket t4b = ticketRepository.save(Ticket.builder()
                .name("Professionnel")
                .description("Accès complet + certification")
                .price(new BigDecimal("150.00"))
                .quantityTotal(30)
                .saleStartDate(now.minusDays(5))
                .saleEndDate(now.plusDays(18))
                .event(event4)
                .build());

        // 5. Bookings for participant
        Booking b1 = bookingRepository.save(Booking.builder()
                .user(participant)
                .ticket(t1a)
                .quantity(2)
                .totalPrice(t1a.getPrice().multiply(BigDecimal.valueOf(2)))
                .status("CONFIRMED")
                .isCheckedIn(false)
                .build());
        t1a.setQuantitySold(t1a.getQuantitySold() + 2);
        t1a.setQuantityAvailable(t1a.getQuantityAvailable() - 2);
        ticketRepository.save(t1a);

        Payment p1 = paymentRepository.save(Payment.builder()
                .booking(b1)
                .amount(b1.getTotalPrice())
                .currency("TND")
                .paymentMethod("CREDIT_CARD")
                .status("COMPLETED")
                .transactionId("TXN-JAZZ-001")
                .build());

        Booking b2 = bookingRepository.save(Booking.builder()
                .user(participant)
                .ticket(t1b)
                .quantity(1)
                .totalPrice(t1b.getPrice())
                .status("CONFIRMED")
                .isCheckedIn(true)
                .checkInDate(now.minusHours(2))
                .build());
        t1b.setQuantitySold(t1b.getQuantitySold() + 1);
        t1b.setQuantityAvailable(t1b.getQuantityAvailable() - 1);
        ticketRepository.save(t1b);

        Payment p2 = paymentRepository.save(Payment.builder()
                .booking(b2)
                .amount(b2.getTotalPrice())
                .currency("TND")
                .paymentMethod("BANK_TRANSFER")
                .status("COMPLETED")
                .transactionId("TXN-JAZZ-002")
                .build());

        Booking b3 = bookingRepository.save(Booking.builder()
                .user(participant)
                .ticket(t2a)
                .quantity(1)
                .totalPrice(t2a.getPrice())
                .status("PENDING")
                .isCheckedIn(false)
                .build());
        t2a.setQuantitySold(t2a.getQuantitySold() + 1);
        t2a.setQuantityAvailable(t2a.getQuantityAvailable() - 1);
        ticketRepository.save(t2a);

        Payment p3 = paymentRepository.save(Payment.builder()
                .booking(b3)
                .amount(b3.getTotalPrice())
                .currency("TND")
                .paymentMethod("CREDIT_CARD")
                .status("PENDING")
                .build());

        // Update event stats via repository native if needed, but quantitySold/Available is enough
    }
}
