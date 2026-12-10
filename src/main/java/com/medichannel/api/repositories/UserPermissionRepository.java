package com.medichannel.api.repositories;

import com.medichannel.api.entities.UserPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserPermissionRepository extends JpaRepository<UserPermission, UserPermission.UserPermissionId> {

    @Query("""
            SELECT up FROM UserPermission up
            JOIN FETCH up.permission
            WHERE up.userId = :userId
            """)
    List<UserPermission> findByUserIdWithPermission(@Param("userId") Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM UserPermission up WHERE up.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
