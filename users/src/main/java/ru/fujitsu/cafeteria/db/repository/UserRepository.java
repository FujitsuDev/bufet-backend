package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.fujitsu.cafeteria.db.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByKeycloakId(UUID keycloakId);
}
