package ru.fujitsu.cafeteria.db.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.fujitsu.cafeteria.db.MenuPosition;

public interface MenuPositionRepository extends JpaRepository<MenuPosition, Long>, JpaSpecificationExecutor<MenuPosition> {
}
