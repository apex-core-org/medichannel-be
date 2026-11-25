package com.medichannel.api.repositories;

import com.medichannel.api.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailHash(String emailHash);

    boolean existsByEmailHash(String emailHash);

    @Query("""
            SELECT DISTINCT u FROM User u
            LEFT JOIN FETCH u.roles r
            LEFT JOIN FETCH r.permissions
            WHERE u.emailHash = :emailHash
            """)
    Optional<User> findByEmailHashWithRolesAndPermissions(@Param("emailHash") String emailHash);

    @Query("""
            SELECT DISTINCT u FROM User u
            LEFT JOIN FETCH u.roles r
            LEFT JOIN FETCH r.permissions
            WHERE u.id = :id
            """)
    Optional<User> findByIdWithRolesAndPermissions(@Param("id") Long id);

    @Query("""
            SELECT COUNT(u) > 0 FROM User u
            JOIN u.roles r
            WHERE r.name = :roleName
            """)
    boolean existsByRoleName(@Param("roleName") String roleName);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN FETCH u.roles r
            WHERE r.name = :roleName
            """)
    List<User> findAllByRoleName(@Param("roleName") String roleName);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN FETCH u.roles r
            WHERE (:roleNamesEmpty = true OR r.name IN :roleNames)
              AND (:#{#active == null} = true OR u.active = :active)
              AND (:#{#emailHash == null} = true OR u.emailHash = :emailHash)
            ORDER BY u.id
            """)
    List<User> findForAccessList(
            @Param("roleNames") Collection<String> roleNames,
            @Param("roleNamesEmpty") boolean roleNamesEmpty,
            @Param("active") Boolean active,
            @Param("emailHash") String emailHash
    );
}
