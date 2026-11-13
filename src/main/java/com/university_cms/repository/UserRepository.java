package com.university_cms.repository;

import com.university_cms.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /** The email must already be in lower case: it is stored in lower case (rule 5). */
    Optional<User> findByEmail(String email);

    /** The email must already be in lower case: it is stored in lower case (rule 5). */
    boolean existsByEmail(String email);
}
