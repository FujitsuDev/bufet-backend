package ru.fujitsu.cafeteria.controller.cafeteria.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.fujitsu.cafeteria.dto.product.CreateProductDto;
import ru.fujitsu.cafeteria.dto.product.MultipartProductDto;
import ru.fujitsu.cafeteria.dto.product.ProductFilter;
import ru.fujitsu.cafeteria.dto.product.ProductListDto;
import ru.fujitsu.cafeteria.dto.product.UpdateProductDto;
import ru.fujitsu.cafeteria.mapper.ProductMapper;
import ru.fujitsu.cafeteria.service.ProductService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;

@Tag(
        name = "API Админов"
)
@RestController
@RequestMapping("admin/products")
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
public class AdminProductController {

    ProductService service;
    ProductMapper mapper;

    @Operation(
            summary = "Справочник продуктов"
    )
    @GetMapping
    public Page<ProductListDto> getAllWithFilters(
            ProductFilter filter,
            Pageable pageable
    ) {
        return service.getWithFilters(filter, pageable)
                .map(mapper::toListDto);
    }

    @Operation(
            summary = "Создать запись продукта"
    )
    @PostMapping(consumes = APPLICATION_JSON_VALUE)
    public void create(
            @Valid @RequestBody CreateProductDto dto
    ) {
        service.create(dto);
    }

    @Operation(summary = "Создать запись продукта",
            description = "В multipart-запросе pictureUrl задаёт сервер. Без файла продукт создаётся без изображения.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Продукт создан"),
                    @ApiResponse(responseCode = "400", description = "Некорректные данные продукта или повреждённое изображение"),
                    @ApiResponse(responseCode = "403", description = "Требуется роль ADMIN"),
                    @ApiResponse(responseCode = "413", description = "Изображение превышает 5 МиБ или запрос превышает 6 МиБ"),
                    @ApiResponse(responseCode = "415", description = "Формат изображения должен быть JPEG, PNG или WebP"),
                    @ApiResponse(responseCode = "503", description = "Хранилище изображений временно недоступно")
            },
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = {
                            @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = CreateProductDto.class)),
                            @Content(mediaType = MULTIPART_FORM_DATA_VALUE,
                                    schema = @Schema(implementation = ProductImageForm.class),
                                    encoding = @Encoding(name = "product", contentType = APPLICATION_JSON_VALUE))
                    }))
    @PostMapping(consumes = MULTIPART_FORM_DATA_VALUE)
    public void createWithImage(
            @Valid @RequestPart("product") MultipartProductDto dto,
            @RequestPart(value = "image", required = false) MultipartFile image
    ) {
        service.create(dto, image);
    }

    @Operation(
            summary = "Обновить запись продукта"
    )
    @PutMapping(path = "{id}", consumes = APPLICATION_JSON_VALUE)
    public void update(
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody UpdateProductDto dto
    ) {
        service.update(id, dto);
    }

    @Operation(summary = "Обновить запись продукта",
            description = "В multipart-запросе pictureUrl задаёт сервер. Без файла текущий адрес сохраняется.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Продукт обновлён"),
                    @ApiResponse(responseCode = "400", description = "Некорректные данные продукта или повреждённое изображение"),
                    @ApiResponse(responseCode = "403", description = "Требуется роль ADMIN"),
                    @ApiResponse(responseCode = "404", description = "Продукт не найден"),
                    @ApiResponse(responseCode = "413", description = "Изображение превышает 5 МиБ или запрос превышает 6 МиБ"),
                    @ApiResponse(responseCode = "415", description = "Формат изображения должен быть JPEG, PNG или WebP"),
                    @ApiResponse(responseCode = "503", description = "Хранилище изображений временно недоступно")
            },
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = {
                            @Content(mediaType = APPLICATION_JSON_VALUE, schema = @Schema(implementation = UpdateProductDto.class)),
                            @Content(mediaType = MULTIPART_FORM_DATA_VALUE,
                                    schema = @Schema(implementation = ProductImageForm.class),
                                    encoding = @Encoding(name = "product", contentType = APPLICATION_JSON_VALUE))
                    }))
    @PutMapping(path = "{id}", consumes = MULTIPART_FORM_DATA_VALUE)
    public void updateWithImage(
            @PathVariable(name = "id") Long id,
            @Valid @RequestPart("product") MultipartProductDto dto,
            @RequestPart(value = "image", required = false) MultipartFile image
    ) {
        service.update(id, dto, image);
    }

    @Operation(
            summary = "Удалить запись продукта"
    )
    @DeleteMapping("{id}")
    public void delete(
            @PathVariable(name = "id") Long id
    ) {
        service.delete(id);
    }

    private record ProductImageForm(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MultipartProductDto product,
            @Schema(type = "string", format = "binary", requiredMode = Schema.RequiredMode.NOT_REQUIRED,
                    description = "JPEG, PNG или WebP. До 5 МиБ и 25 мегапикселей.") MultipartFile image
    ) {}
}
