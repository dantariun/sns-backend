package com.showme.core.repository.notification;

import com.showme.core.entity.notification.Notification;
import com.showme.core.entity.notification.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByReceiverIdAndActorIdAndTypeAndTargetIdAndCreatedAtAfter(
            Long receiverId, Long actorId, NotificationType type, Long targetId, LocalDateTime after);

    long countByReceiverIdAndReadAtIsNull(Long receiverId);

    Optional<Notification> findByIdAndReceiverId(Long id, Long receiverId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Notification n set n.readAt = :now where n.receiverId = :receiverId and n.readAt is null")
    int readAll(@Param("receiverId") Long receiverId, @Param("now") LocalDateTime now);
}
