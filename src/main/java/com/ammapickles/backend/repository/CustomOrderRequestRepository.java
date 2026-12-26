package com.ammapickles.backend.repository;

import com.ammapickles.backend.entity.CustomOrderRequest;
import com.ammapickles.backend.entity.CustomOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CustomOrderRequestRepository extends JpaRepository<CustomOrderRequest, Long> {

    /**
     * Count custom orders placed by phone or user ID in the given time window (e.g. last 24h).
     */
    @Query("SELECT COUNT(c) FROM CustomOrderRequest c WHERE " +
           "((:phone IS NOT NULL AND :phone != '' AND c.phoneNumber = :phone) " +
           " OR (:userId IS NOT NULL AND c.user.id = :userId)) " +
           "AND c.createdAt >= :since")
    long countOrdersSince(@Param("phone") String phone,
                          @Param("userId") Long userId,
                          @Param("since") LocalDateTime since);

    Page<CustomOrderRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<CustomOrderRequest> findByStatusOrderByCreatedAtDesc(CustomOrderStatus status, Pageable pageable);

    @Query("SELECT c.status, COUNT(c) FROM CustomOrderRequest c GROUP BY c.status")
    List<Object[]> countGroupedByStatus();

    List<CustomOrderRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByStatus(CustomOrderStatus status);

    @Query("SELECT c FROM CustomOrderRequest c LEFT JOIN FETCH c.user WHERE c.id = :id")
    Optional<CustomOrderRequest> findByIdWithUser(@Param("id") Long id);

    CustomOrderRequest findBySessionId(String sessionId);

    /**
     * Only fetch active/confirmed custom orders belonging to this user account.
     * Unconfirmed requests (NEW, CONTACTED) remain in discussion and are not shown as orders yet.
     */
    @Query("SELECT c FROM CustomOrderRequest c WHERE c.user.id = :userId " +
           "AND c.status IN (com.ammapickles.backend.entity.CustomOrderStatus.CONFIRMED, " +
           "com.ammapickles.backend.entity.CustomOrderStatus.PREPARING, " +
           "com.ammapickles.backend.entity.CustomOrderStatus.SHIPPED, " +
           "com.ammapickles.backend.entity.CustomOrderStatus.DELIVERED, " +
           "com.ammapickles.backend.entity.CustomOrderStatus.COMPLETED) " +
           "ORDER BY c.createdAt DESC")
    List<CustomOrderRequest> findConfirmedByUserId(@Param("userId") Long userId);
}
