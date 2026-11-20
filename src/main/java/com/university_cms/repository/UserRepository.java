package com.university_cms.repository;

import com.university_cms.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /** Email is compared without regard to case; LOWER on both sides lets PostgreSQL use the lower(email) index. */
    @Query("""
            SELECT user
            FROM User user
            WHERE LOWER(user.email) = LOWER(:email)
            """)
    Optional<User> findByEmail(@Param("email") String email);

    /** Loads the roles together with the user: the roles are lazy, and login needs them outside a transaction. */
    @Query("""
            SELECT user
            FROM User user
                LEFT JOIN FETCH user.roles
            WHERE LOWER(user.email) = LOWER(:email)
            """)
    Optional<User> findByEmailWithRoles(@Param("email") String email);

    @Query("""
            SELECT user.email
            FROM User user
            ORDER BY LOWER(user.email)
            """)
    List<String> findAllEmails();

    @Query("""
            SELECT COUNT(user) > 0
            FROM User user
            WHERE LOWER(user.email) = LOWER(:email)
            """)
    boolean existsByEmail(@Param("email") String email);

}
