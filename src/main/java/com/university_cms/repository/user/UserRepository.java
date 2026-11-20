package com.university_cms.repository.user;

import com.university_cms.model.user.User;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /** Loads every user with the roles in one query, for the table of the admin panel. */
    @Override
    @EntityGraph(attributePaths = "roles")
    List<User> findAll(Sort sort);

    @Query("""
            SELECT user
            FROM User user
            WHERE user.email = :email
            """)
    Optional<User> findByEmail(@Param("email") String email);

    @Query("""
            SELECT user
            FROM User user
                LEFT JOIN FETCH user.roles
            WHERE user.email = :email
            """)
    Optional<User> findByEmailWithRoles(@Param("email") String email);

    @Query("""
            SELECT user.email
            FROM User user
            ORDER BY user.email
            """)
    List<String> findAllEmails();

    @Query("""
            SELECT COUNT(user) > 0
            FROM User user
            WHERE user.email = :email
            """)
    boolean existsByEmail(@Param("email") String email);

}
