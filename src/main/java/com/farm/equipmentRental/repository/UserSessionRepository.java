package com.farm.equipmentRental.repository;

import com.farm.equipmentRental.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, String> {

    Optional<UserSession> findByIdAndRevokedFalse(String id);

    Optional<UserSession> findByRefreshTokenHashAndRevokedFalse(String refreshTokenHash);

    List<UserSession> findByUserIdAndRevokedFalseAndExpiresAtAfterOrderByLastAccessedAtDesc(
            Long userId, LocalDateTime now);

    @Modifying
    @Query("UPDATE UserSession s SET s.revoked = true WHERE s.user.id = :userId AND s.revoked = false")
    int revokeAllActiveByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("UPDATE UserSession s SET s.revoked = true WHERE s.id = :sessionId AND s.user.id = :userId AND s.revoked = false")
    int revokeByIdAndUserId(@Param("sessionId") String sessionId, @Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM UserSession s WHERE s.expiresAt < :cutoff OR s.revoked = true")
    int purgeExpiredOrRevoked(@Param("cutoff") LocalDateTime cutoff);
}
