package ru.fujitsu.cafeteria.db;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.FieldNameConstants;

import java.math.BigDecimal;

@Entity
@Table(
        name = "menu_positions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "product-menu-position-constraint",
                        columnNames = {"product_id", "cafeteria_id"}
                )
        }
)
@FieldDefaults(level = AccessLevel.PRIVATE)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@FieldNameConstants
public class MenuPosition {

    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "menu-position-id-gen"
    )
    @SequenceGenerator(
            name = "menu-position-id-gen",
            sequenceName = "menu_position_id_seq",
            allocationSize = 1
    )
    Long id;

    @Version
    Long version;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cafeteria_id", nullable = false)
    Cafeteria cafeteria;

    @Column(nullable = false)
    Integer availableCount = 0;

    @Column(nullable = false, precision = 19, scale = 2)
    BigDecimal pricePerUnit;
}
