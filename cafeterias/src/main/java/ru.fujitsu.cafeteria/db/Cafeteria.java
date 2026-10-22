package ru.fujitsu.cafeteria.db;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.FieldNameConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "cafeterias")
@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@FieldNameConstants
public class Cafeteria {

    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "cafeteria-id-gen"
    )
    @SequenceGenerator(
            name = "cafeteria-id-gen",
            sequenceName = "cafeteria_id_seq",
            allocationSize = 1
    )
    Long id;

    @OneToMany(
            mappedBy = "cafeteria",
            orphanRemoval = true,
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL
    )
    List<MenuPosition> menuPositions = new ArrayList<>();

    @Column(nullable = false)
    UUID sellerId;

    String title;

    String address;

    boolean isActive = true;
}
