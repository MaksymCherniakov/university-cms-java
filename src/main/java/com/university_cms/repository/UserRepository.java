package com.university_cms.repository;

import com.university_cms.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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

    @Query("""
            SELECT COUNT(user) > 0
            FROM User user
            WHERE LOWER(user.email) = LOWER(:email)
            """)
    boolean existsByEmail(@Param("email") String email);

}
