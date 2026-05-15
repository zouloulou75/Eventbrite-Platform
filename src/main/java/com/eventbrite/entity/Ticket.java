package com.eventbrite.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Entity
@Table(name = "tickets")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(exclude = {"event", "bookings"})
@ToString(exclude = {"event", "bookings"})
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private Integer quantityTotal;

    @Builder.Default
    @Column(nullable = false)
    private Integer quantitySold = 0;

    @Column(nullable = false)
    private Integer quantityAvailable;

    @Column(nullable = false)
    private LocalDateTime saleStartDate;

    @Column(nullable = false)
    private LocalDateTime saleEndDate;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Builder.Default
    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL)
    private Set<Booking> bookings = new HashSet<>();

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        quantityAvailable = quantityTotal;
        if (quantitySold == null) {
            quantitySold = 0;
        }
    }

    @PreUpdate
    public void onUpdate() {
        quantityAvailable = Math.max(0, quantityTotal - quantitySold);
    }

    public boolean isAvailable() {
        LocalDateTime now = LocalDateTime.now();
        return isActive
                && quantityAvailable != null
                && quantityAvailable > 0
                && (now.isEqual(saleStartDate) || now.isAfter(saleStartDate))
                && (now.isEqual(saleEndDate) || now.isBefore(saleEndDate));
    }

    public void incrementSold(int amount) {
        quantitySold = quantitySold + amount;
        quantityAvailable = Math.max(0, quantityTotal - quantitySold);
    }
}
