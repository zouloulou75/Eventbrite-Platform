package com.eventbrite.repository;

import com.eventbrite.entity.Event;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long> {

    @EntityGraph(attributePaths = {"organizer", "organizer.user", "tickets"})
    Optional<Event> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"organizer", "organizer.user"})
    Page<Event> findByStatusAndIsPublicTrue(String status, Pageable pageable);

    @EntityGraph(attributePaths = {"organizer", "tickets"})
    List<Event> findByOrganizerId(Long organizerId);

    @Query(
            value = """
                    SELECT DISTINCT e
                    FROM Event e
                    JOIN FETCH e.organizer o
                    JOIN FETCH o.user ou
                    LEFT JOIN FETCH e.tickets t
                    WHERE (:keyword IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(COALESCE(e.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
                      AND (:category IS NULL OR e.category = :category)
                      AND (:city IS NULL OR e.city = :city)
                      AND (CAST(:startDateFrom AS java.time.LocalDateTime) IS NULL OR e.startDate >= :startDateFrom)
                      AND (CAST(:startDateTo AS java.time.LocalDateTime) IS NULL OR e.startDate <= :startDateTo)
                      AND (:status IS NULL OR e.status = :status)
                      AND (CAST(:isPublic AS java.lang.Boolean) IS NULL OR e.isPublic = :isPublic)
                      AND e.status <> 'CANCELLED'
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT e)
                    FROM Event e
                    WHERE (:keyword IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(COALESCE(e.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
                      AND (:category IS NULL OR e.category = :category)
                      AND (:city IS NULL OR e.city = :city)
                      AND (CAST(:startDateFrom AS java.time.LocalDateTime) IS NULL OR e.startDate >= :startDateFrom)
                      AND (CAST(:startDateTo AS java.time.LocalDateTime) IS NULL OR e.startDate <= :startDateTo)
                      AND (:status IS NULL OR e.status = :status)
                      AND (CAST(:isPublic AS java.lang.Boolean) IS NULL OR e.isPublic = :isPublic)
                      AND e.status <> 'CANCELLED'
                    """
    )
    Page<Event> findWithFilters(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("city") String city,
            @Param("startDateFrom") LocalDateTime startDateFrom,
            @Param("startDateTo") LocalDateTime startDateTo,
            @Param("status") String status,
            @Param("isPublic") Boolean isPublic,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT DISTINCT e
                    FROM Event e
                    JOIN e.tickets t
                    WHERE e.status = 'PUBLISHED'
                      AND e.isPublic = true
                      AND (:minPrice IS NULL OR t.price >= :minPrice)
                      AND (:maxPrice IS NULL OR t.price <= :maxPrice)
                    """,
            countQuery = """
                    SELECT COUNT(DISTINCT e)
                    FROM Event e
                    JOIN e.tickets t
                    WHERE e.status = 'PUBLISHED'
                      AND e.isPublic = true
                      AND (:minPrice IS NULL OR t.price >= :minPrice)
                      AND (:maxPrice IS NULL OR t.price <= :maxPrice)
                    """
    )
    Page<Event> findByTicketPriceRange(
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"organizer", "tickets"})
    @Query("SELECT e FROM Event e WHERE e.startDate > :now AND e.status <> 'CANCELLED'")
    Page<Event> findUpcomingEvents(@Param("now") LocalDateTime now, Pageable pageable);
}