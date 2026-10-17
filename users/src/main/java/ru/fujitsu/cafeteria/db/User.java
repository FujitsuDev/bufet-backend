package ru.fujitsu.cafeteria.db;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import ru.fujitsu.cafeteria.enumiration.Role;

import java.util.UUID;

@Entity
@Table(name = "users")
@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "user-id-gen"
    )
    @SequenceGenerator(
            name = "user-id-gen",
            sequenceName = "user_id_seq",
            allocationSize = 1
    )
    Long id;

    @Column(nullable = false, unique = true)
    UUID keycloakId;

    @Column(nullable = false, unique = true)
    String username;

    @Column(nullable = false, unique = true)
    String email;

    @Column(nullable = false)
    String firstName;

    @Column(nullable = false)
    String lastName;

    @Enumerated(EnumType.STRING)
    Role role;
}
