package com.eventbrite.repository;

import com.eventbrite.entity.Event;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
    Set<Event> findByOrganizerId(Long organizerId);

    @Query(
            value = """
                    SELECT e.id
                    FROM Event e
                    WHERE (:keyword IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(COALESCE(e.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
                      AND (:category IS NULL OR e.category = :category)
                      AND (:city IS NULL OR LOWER(COALESCE(e.city, '')) LIKE LOWER(CONCAT('%', :city, '%')))
                      AND e.startDate >= COALESCE(:startDateFrom, e.startDate)
                      AND e.startDate <= COALESCE(:startDateTo, e.startDate)
                      AND (:status IS NULL OR e.status = :status)
                      AND (:isPublic IS NULL OR e.isPublic = :isPublic)
                      AND e.status <> 'CANCELLED'
                      AND (
                          (:minPrice IS NULL AND :maxPrice IS NULL)
                          OR EXISTS (
                              SELECT t
                              FROM e.tickets t
                              WHERE (:minPrice IS NULL OR t.price >= :minPrice)
                                AND (:maxPrice IS NULL OR t.price <= :maxPrice)
                          )
                      )
                    """,
            countQuery = """
                    SELECT COUNT(e)
                    FROM Event e
                    WHERE (:keyword IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(COALESCE(e.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
                      AND (:category IS NULL OR e.category = :category)
                      AND (:city IS NULL OR LOWER(COALESCE(e.city, '')) LIKE LOWER(CONCAT('%', :city, '%')))
                      AND e.startDate >= COALESCE(:startDateFrom, e.startDate)
                      AND e.startDate <= COALESCE(:startDateTo, e.startDate)
                      AND (:status IS NULL OR e.status = :status)
                      AND (:isPublic IS NULL OR e.isPublic = :isPublic)
                      AND e.status <> 'CANCELLED'
                      AND (
                          (:minPrice IS NULL AND :maxPrice IS NULL)
                          OR EXISTS (
                              SELECT t
                              FROM e.tickets t
                              WHERE (:minPrice IS NULL OR t.price >= :minPrice)
                                AND (:maxPrice IS NULL OR t.price <= :maxPrice)
                          )
                      )
                    """
    )
    Page<Long> findEventIdsWithFilters(
            @Param("keyword") String keyword,
            @Param("category") String category,
            @Param("city") String city,
            @Param("startDateFrom") LocalDateTime startDateFrom,
            @Param("startDateTo") LocalDateTime startDateTo,
            @Param("status") String status,
            @Param("isPublic") Boolean isPublic,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable
    );

    @Query("""
            SELECT DISTINCT e
            FROM Event e
            JOIN FETCH e.organizer o
            JOIN FETCH o.user
            LEFT JOIN FETCH e.tickets
            WHERE e.id IN :ids
            """)
    List<Event> findWithDetailsByIds(@Param("ids") List<Long> ids);

    @Query(
            value = "SELECT e.id FROM Event e WHERE e.startDate > :now AND e.status <> 'CANCELLED'",
            countQuery = "SELECT COUNT(e) FROM Event e WHERE e.startDate > :now AND e.status <> 'CANCELLED'"
    )
    Page<Long> findUpcomingEventIds(@Param("now") LocalDateTime now, Pageable pageable);
}
