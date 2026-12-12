package ru.fujitsu.cafeteria.service;

public class ProductCategoryNotFoundException extends RuntimeException {
    public ProductCategoryNotFoundException(Long categoryId) {
        super("Product category " + categoryId + " does not exist");
    }
}
