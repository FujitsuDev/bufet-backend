package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.db.repository.CategoryRepository;
import ru.fujitsu.cafeteria.db.repository.ProductRepository;
import ru.fujitsu.cafeteria.db.specification.ProductSpecification;
import ru.fujitsu.cafeteria.dto.product.CreateProductDto;
import ru.fujitsu.cafeteria.dto.product.MultipartProductDto;
import ru.fujitsu.cafeteria.dto.product.ProductFilter;
import ru.fujitsu.cafeteria.dto.product.UpdateProductDto;
import ru.fujitsu.cafeteria.mapper.ProductMapper;
import ru.fujitsu.cafeteria.service.ProductCategoryNotFoundException;
import ru.fujitsu.cafeteria.service.ProductService;
import ru.fujitsu.cafeteria.storage.ProductImageException;
import ru.fujitsu.cafeteria.storage.ProductImageStorage;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class ProductServiceImpl implements ProductService {

    ProductRepository repository;
    ProductMapper mapper;

    CategoryRepository categoryRepository;
    ProductImageStorage imageStorage;

    @Override
    public void create(CreateProductDto dto) {
        Category category = categoryRepository.findById(dto.getCategoryId()).orElseThrow(EntityNotFoundException::new);

        repository.save(mapper.create(dto, category));
    }

    @Override
    public void create(MultipartProductDto dto, MultipartFile image) {
        Category category = requireMultipartCategory(dto.categoryId());
        String pictureUrl = image == null ? null : uploadImage(image);
        repository.save(mapper.create(dto, category, pictureUrl));
    }

    @Override
    public void update(Long id, UpdateProductDto dto) {
        Product product = repository.findForUpdate(id)
                .orElseThrow(EntityNotFoundException::new);

        Category category = categoryRepository.findById(dto.getCategoryId()).orElseThrow(EntityNotFoundException::new);

        mapper.update(product, category, dto);

        repository.save(product);
    }

    @Override
    public void update(Long id, MultipartProductDto dto, MultipartFile image) {
        Product product = repository.findForUpdate(id).orElseThrow(EntityNotFoundException::new);
        Category category = requireMultipartCategory(dto.categoryId());
        if (image != null) {
            product.setPictureUrl(uploadImage(image));
        }
        mapper.update(product, category, dto);
        repository.save(product);
    }

    private Category requireMultipartCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ProductCategoryNotFoundException(id));
    }

    private String uploadImage(MultipartFile image) {
        var storedImage = imageStorage.upload(image);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    try {
                        imageStorage.delete(storedImage);
                    } catch (ProductImageException e) {
                        log.warn("Could not remove product image {} after rollback", storedImage.key(), e);
                    }
                } else if (status == STATUS_UNKNOWN) {
                    log.warn("Unknown transaction outcome for product image {}", storedImage.key());
                }
            }
        });
        return storedImage.url();
    }

    @Override
    public void delete(Long id) {
        Product product = repository.findById(id).orElseThrow(EntityNotFoundException::new);
        if (repository.hasMenuPositions(id)) {
            throw new DataIntegrityViolationException("Product is used by menu positions");
        }
        repository.delete(product);
    }

    @Override
    public Page<Product> getWithFilters(ProductFilter filter, Pageable pageable) {
        return repository.findAll(ProductSpecification.formSpecification(filter), pageable);
    }

}
