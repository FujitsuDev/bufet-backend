package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.fujitsu.cafeteria.client.KeycloakClient;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;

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
    KeycloakClient keycloakClient;

    @InjectMocks
    CafeteriaServiceImpl service;

    @Test
    void changeSellerShouldAssignSellerAndSetCafeteriaIdInKeycloak() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, null);
        when(repository.findById(1L)).thenReturn(Optional.of(cafeteria));
        when(repository.findBySellerId(sellerId)).thenReturn(Optional.empty());

        service.changeSeller(1L, changeSellerDto(sellerId));

        assertThat(cafeteria.getSellerId()).isEqualTo(sellerId);
        verify(repository).flush();
        verify(keycloakClient).setUserCafeteriaId(sellerId, 1L);
        verifyNoMoreInteractions(keycloakClient);
    }

    @Test
    void changeSellerShouldClearCafeteriaIdOfPreviousSellerInKeycloak() {
        UUID previousSellerId = UUID.randomUUID();
        UUID newSellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, previousSellerId);
        when(repository.findById(1L)).thenReturn(Optional.of(cafeteria));
        when(repository.findBySellerId(newSellerId)).thenReturn(Optional.empty());

        service.changeSeller(1L, changeSellerDto(newSellerId));

        assertThat(cafeteria.getSellerId()).isEqualTo(newSellerId);

        InOrder keycloakCalls = inOrder(keycloakClient);
        keycloakCalls.verify(keycloakClient).setUserCafeteriaId(newSellerId, 1L);
        keycloakCalls.verify(keycloakClient).setUserCafeteriaId(previousSellerId, null);
        verifyNoMoreInteractions(keycloakClient);
    }

    @Test
    void changeSellerShouldDetachSellerFromPreviousCafeteria() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria previousCafeteria = cafeteria(1L, sellerId);
        Cafeteria newCafeteria = cafeteria(2L, null);
        when(repository.findById(2L)).thenReturn(Optional.of(newCafeteria));
        when(repository.findBySellerId(sellerId)).thenReturn(Optional.of(previousCafeteria));

        service.changeSeller(2L, changeSellerDto(sellerId));

        assertThat(previousCafeteria.getSellerId()).isNull();
        assertThat(newCafeteria.getSellerId()).isEqualTo(sellerId);
        verify(repository, atLeastOnce()).flush();
        verify(keycloakClient).setUserCafeteriaId(sellerId, 2L);
        verifyNoMoreInteractions(keycloakClient);
    }

    @Test
    void changeSellerShouldDoNothingWhenSellerIsNotChanged() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, sellerId);
        when(repository.findById(1L)).thenReturn(Optional.of(cafeteria));

        service.changeSeller(1L, changeSellerDto(sellerId));

        verify(repository, never()).findBySellerId(any());
        verify(repository, never()).save(any());
        verify(repository, never()).flush();
        verifyNoInteractions(keycloakClient);
    }

    @Test
    void changeSellerShouldRemoveSellerWhenNewSellerIdIsNull() {
        UUID previousSellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, previousSellerId);
        when(repository.findById(1L)).thenReturn(Optional.of(cafeteria));

        service.changeSeller(1L, changeSellerDto(null));

        assertThat(cafeteria.getSellerId()).isNull();
        verify(keycloakClient).setUserCafeteriaId(previousSellerId, null);
        verifyNoMoreInteractions(keycloakClient);
    }

    @Test
    void changeSellerShouldFailWhenCafeteriaIsMissing() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeSeller(9L, changeSellerDto(UUID.randomUUID())))
                .isInstanceOf(EntityNotFoundException.class);

        verifyNoInteractions(keycloakClient);
    }

    @Test
    void removeSellerShouldResetCafeteriaIdInKeycloak() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, sellerId);
        when(repository.findById(1L)).thenReturn(Optional.of(cafeteria));

        service.removeSeller(1L);

        assertThat(cafeteria.getSellerId()).isNull();
        verify(repository).flush();
        verify(keycloakClient).setUserCafeteriaId(sellerId, null);
        verifyNoMoreInteractions(keycloakClient);
    }

    @Test
    void removeSellerShouldDoNothingWhenCafeteriaHasNoSeller() {
        Cafeteria cafeteria = cafeteria(1L, null);
        when(repository.findById(1L)).thenReturn(Optional.of(cafeteria));

        service.removeSeller(1L);

        assertThat(cafeteria.getSellerId()).isNull();
        verify(repository, never()).flush();
        verifyNoInteractions(keycloakClient);
    }

    @Test
    void removeSellerShouldFailWhenCafeteriaIsMissing() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeSeller(9L))
                .isInstanceOf(EntityNotFoundException.class);

        verifyNoInteractions(keycloakClient);
    }

    @Test
    void deleteByIdShouldResetSellerCafeteriaIdInKeycloak() {
        UUID sellerId = UUID.randomUUID();
        Cafeteria cafeteria = cafeteria(1L, sellerId);
        when(repository.findById(1L)).thenReturn(Optional.of(cafeteria));

        service.deleteById(1L);

        assertThat(cafeteria.getSellerId()).isNull();
        verify(keycloakClient).setUserCafeteriaId(sellerId, null);
        verify(repository).delete(cafeteria);
    }

    @Test
    void deleteByIdShouldDeleteCafeteriaWithoutSeller() {
        Cafeteria cafeteria = cafeteria(1L, null);
        when(repository.findById(1L)).thenReturn(Optional.of(cafeteria));

        service.deleteById(1L);

        verifyNoInteractions(keycloakClient);
        verify(repository).delete(cafeteria);
    }

    private Cafeteria cafeteria(Long id, UUID sellerId) {
        Cafeteria cafeteria = new Cafeteria();
        cafeteria.setId(id);
        cafeteria.setSellerId(sellerId);
        return cafeteria;
    }

    private ChangeSellerDto changeSellerDto(UUID sellerId) {
        ChangeSellerDto dto = new ChangeSellerDto();
        dto.setNewSellerId(sellerId);
        return dto;
    }

}
