package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.User;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.service.SellerAssignmentOutbox;
import ru.fujitsu.cafeteria.service.SellerCafeteriaAccess;
import ru.fujitsu.cafeteria.service.UserService;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CafeteriaServiceImplTest {

    @Mock
    CafeteriaRepository repository;

    @Mock
    CafeteriaMapper mapper;

    @Mock
    SellerAssignmentOutbox outbox;

    @Mock
    SellerCafeteriaAccess sellerAccess;

    @Mock
    UserService users;

    @InjectMocks
    CafeteriaServiceImpl service;

    @Test
    void changeSellerShouldAssignSellerAndSetCafeteriaIdInOutbox() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, null);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));
        when(repository.lockBySellerId(sellerId)).thenReturn(Optional.empty());
        allowSeller(sellerId);

        service.changeSeller(1L, changeSellerDto(sellerId));

        assertThat(cafeteria.getSellerIds()).containsExactly(sellerId);
        verify(repository).flush();
        verify(outbox).enqueue(sellerId);

    }

    @Test
    void changeSellerShouldClearCafeteriaIdOfPreviousSellerInOutbox() {
        UUID previousSellerId = UUID.randomUUID();
        UUID newSellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, previousSellerId);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));
        when(repository.lockBySellerId(newSellerId)).thenReturn(Optional.empty());
        allowSeller(newSellerId);

        service.changeSeller(1L, changeSellerDto(newSellerId));

        assertThat(cafeteria.getSellerIds()).containsExactly(newSellerId);

        InOrder keycloakCalls = inOrder(outbox);
        keycloakCalls.verify(outbox).enqueue(newSellerId);
        keycloakCalls.verify(outbox).enqueue(previousSellerId);

    }

    @Test
    void changeSellerShouldDetachSellerFromPreviousCafeteria() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria previousCafeteria = cafeteria(1L, sellerId);
        Cafeteria newCafeteria = cafeteria(2L, null);
        when(repository.lockById(2L)).thenReturn(Optional.of(newCafeteria));
        when(repository.lockBySellerId(sellerId)).thenReturn(Optional.of(previousCafeteria));
        allowSeller(sellerId);

        service.changeSeller(2L, changeSellerDto(sellerId));

        assertThat(previousCafeteria.getSellerIds()).isEmpty();
        assertThat(newCafeteria.getSellerIds()).containsExactly(sellerId);
        verify(repository, atLeastOnce()).flush();
        verify(outbox).enqueue(sellerId);

    }

    @Test
    void changeSellerShouldDoNothingWhenSellerIsNotChanged() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, sellerId);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));

        service.changeSeller(1L, changeSellerDto(sellerId));

        verify(repository, never()).lockBySellerId(any());
        verify(repository, never()).save(any());
        verify(repository, never()).flush();
        verify(outbox, never()).enqueue(any());
    }

    @Test
    void changeSellerShouldRemoveSellerWhenNewSellerIdIsNull() {
        UUID previousSellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, previousSellerId);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));

        service.changeSeller(1L, changeSellerDto(null));

        assertThat(cafeteria.getSellerIds()).isEmpty();
        verify(outbox).enqueue(previousSellerId);

    }

    @Test
    void changeSellerShouldFailWhenCafeteriaIsMissing() {
        when(repository.lockById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeSeller(9L, changeSellerDto(UUID.randomUUID())))
                .isInstanceOf(EntityNotFoundException.class);

        verify(outbox, never()).enqueue(any());
    }

    @Test
    void removeSellerShouldResetCafeteriaIdInOutbox() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, sellerId);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));

        service.removeSeller(1L);

        assertThat(cafeteria.getSellerIds()).isEmpty();
        verify(repository).flush();
        verify(outbox).enqueue(sellerId);

    }

    @Test
    void removeSellerShouldDoNothingWhenCafeteriaHasNoSeller() {
        Cafeteria cafeteria = cafeteria(1L, null);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));

        service.removeSeller(1L);

        assertThat(cafeteria.getSellerIds()).isEmpty();
        verify(repository, never()).flush();
        verify(outbox, never()).enqueue(any());
    }

    @Test
    void removeSellerShouldFailWhenCafeteriaIsMissing() {
        when(repository.lockById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeSeller(9L))
                .isInstanceOf(EntityNotFoundException.class);

        verify(outbox, never()).enqueue(any());
    }

    @Test
    void deleteByIdShouldResetSellerCafeteriaIdInOutbox() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, sellerId);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));

        service.deleteById(1L);

        verify(outbox).enqueue(sellerId);
        verify(repository).delete(cafeteria);
    }

    @Test
    void deleteByIdShouldDeleteCafeteriaWithoutSeller() {
        Cafeteria cafeteria = cafeteria(1L, null);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));

        service.deleteById(1L);

        verify(outbox, never()).enqueue(any());
        verify(repository).delete(cafeteria);
    }

    @Test
    void rejectsDeletionWithActiveReservationsBeforeEnqueuing() {
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria(1L, UUID.randomUUID())));
        when(repository.hasActiveReservations(1L)).thenReturn(true);
        assertThatThrownBy(() -> service.deleteById(1L))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        verify(outbox, never()).enqueue(any());
        verify(repository, never()).delete(any());
    }

    @Test
    void listsOnlyActiveCafeterias() {
        service.findAll();
        verify(repository).findAll(org.springframework.data.domain.Sort.by("id"));
    }

    @Test
    void adminListIncludesClosedCafeterias() {
        service.findAllForAdmin();
        verify(repository).findAllByOrderByTitleAscIdAsc();
    }

    @Test
    void doesNotMoveOrReplaceSellerWhenAccountIsBlockedOrHasAnotherRole() {
        var sellerId = UUID.randomUUID();
        var previousSellerId = UUID.randomUUID();
        var cafeteria = cafeteria(1L, previousSellerId);
        var user = new User();
        user.setRole(Role.SELLER);
        user.setEnabled(false);
        when(repository.lockById(1L)).thenReturn(Optional.of(cafeteria));
        when(users.lockAccount(sellerId)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.changeSeller(1L, changeSellerDto(sellerId)))
                .isInstanceOf(ResponseStatusException.class);
        user.setRole(Role.CLIENT);
        user.setEnabled(true);
        assertThatThrownBy(() -> service.changeSeller(1L, changeSellerDto(sellerId)))
                .isInstanceOf(ResponseStatusException.class);

        assertThat(cafeteria.getSellerIds()).containsExactly(previousSellerId);
        verify(repository, never()).lockBySellerId(any());
        verify(outbox, never()).enqueue(any());
    }

    private void allowSeller(UUID sellerId) {
        var user = new User();
        user.setRole(Role.SELLER);
        when(users.lockAccount(sellerId)).thenReturn(Optional.of(user));
    }

    private Cafeteria cafeteria(Long id, UUID sellerId) {
        Cafeteria cafeteria = new Cafeteria();
        cafeteria.setId(id);
        if (sellerId != null) {
            cafeteria.getSellerIds().add(sellerId);
        }
        return cafeteria;
    }

    private ChangeSellerDto changeSellerDto(UUID sellerId) {
        ChangeSellerDto dto = new ChangeSellerDto();
        dto.setNewSellerId(sellerId);
        return dto;
    }

}
