package com.example.users.unit;

import com.example.users.application.query.UserQueryService;
import com.example.users.domain.model.User;
import com.example.users.domain.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserQueryServiceTest {

    private static final UUID ID = UUID.randomUUID();

    @Mock
    UserRepository userRepository;

    @InjectMocks
    UserQueryService service;

    @Test
    void findAll_returnsUsers() {
        User user = new User();
        when(userRepository.findAll()).thenReturn(List.of(user));

        assertThat(service.findAll()).containsExactly(user);
    }

    @Test
    void findById_returnsUser() {
        User user = new User();
        when(userRepository.findById(ID)).thenReturn(Optional.of(user));

        assertThat(service.findById(ID)).isSameAs(user);
    }

    @Test
    void findById_unknownUser() {
        when(userRepository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(ID.toString());
    }
}
