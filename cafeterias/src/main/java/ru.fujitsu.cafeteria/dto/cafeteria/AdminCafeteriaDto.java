package ru.fujitsu.cafeteria.dto.cafeteria;

import java.util.List;
import java.util.UUID;

public record AdminCafeteriaDto(
        Long id, String title, String address, boolean active, List<Seller> sellers
) {
    public record Seller(UUID id, String username, String firstName, String lastName, boolean available) {}
}
