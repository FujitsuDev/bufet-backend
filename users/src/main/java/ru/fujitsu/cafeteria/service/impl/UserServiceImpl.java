package ru.fujitsu.cafeteria.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.db.repository.UserRepository;
import ru.fujitsu.cafeteria.dto.UserCreateDto;
import ru.fujitsu.cafeteria.mapper.UserMapper;
import ru.fujitsu.cafeteria.service.UserService;

import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    UserRepository repository;
    UserMapper mapper;

    @Override
    public Optional<User> findByKeycloakId(UUID keycloakId) {
        return repository.findByKeycloakId(keycloakId);
    }

    @Override
    public User create(UserCreateDto dto) {
        return repository.save(mapper.create(dto));
    }
}
