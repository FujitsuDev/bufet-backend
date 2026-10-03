package ru.fujitsu.cafeteria.service;

import ru.fujitsu.cafeteria.db.Category;

import java.util.List;

public interface CategoryService {
    List<Category> findAll();
}
