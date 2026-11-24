package com.medichannel.api.repositories;

import com.medichannel.api.entities.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(String name);

    @Query("""
            SELECT r FROM Role r
            LEFT JOIN FETCH r.permissions
            WHERE r.name = :name
            """)
    Optional<Role> findByNameWithPermissions(@Param("name") String name);

    @Query("""
            SELECT r FROM Role r
            LEFT JOIN FETCH r.permissions
            WHERE r.id = :id
            """)
    Optional<Role> findByIdWithPermissions(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT r FROM Role r
            LEFT JOIN FETCH r.permissions
            ORDER BY r.name
            """)
    List<Role> findAllWithPermissions();

    @Query("""
            SELECT COUNT(u) FROM User u
            JOIN u.roles r
            WHERE r.id = :roleId
            """)
    long countUsersByRoleId(@Param("roleId") Long roleId);
}
