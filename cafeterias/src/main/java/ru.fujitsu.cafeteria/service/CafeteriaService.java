package ru.fujitsu.cafeteria.service;

import ru.fujitsu.cafeteria.db.Cafeteria;

import java.util.List;

public interface CafeteriaService {
    List<Cafeteria> findAll();

    void updateActiveState(Long id, boolean newActiveState);
}
