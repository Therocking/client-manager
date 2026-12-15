package com.example.users.unit;

import com.example.users.application.command.CreateUserCommand;
import com.example.users.application.command.UpdateUserCommand;
import com.example.users.application.command.UserCommandService;
import com.example.users.domain.model.User;
import com.example.users.domain.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserCommandServiceTest {

    private static final UUID ID = UUID.randomUUID();

    @Mock
    UserRepository userRepository;

    @InjectMocks
    UserCommandService service;

    @Test
    void create_savesUser() {
        when(userRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        User user = service.create(new CreateUserCommand("Jane", "Doe", "jane@example.com", "photo.png"));

        assertThat(user)
                .extracting(User::getFirstname, User::getLastname, User::getEmail, User::getPhoto)
                .containsExactly("Jane", "Doe", "jane@example.com", "photo.png");
    }

    @Test
    void update_changesExistingUser() {
        User existing = User.builder().id(ID).firstname("Old").lastname("Old").email("old@example.com").build();
        when(userRepository.findById(ID)).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);

        User user = service.update(new UpdateUserCommand(ID, "Jane", "Doe", "jane@example.com", "photo.png"));

        assertThat(user)
                .extracting(User::getId, User::getFirstname, User::getLastname, User::getEmail, User::getPhoto)
                .containsExactly(ID, "Jane", "Doe", "jane@example.com", "photo.png");
    }

    @Test
    void update_unknownUser() {
        when(userRepository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(new UpdateUserCommand(ID, "a", "b", "c@example.com", null)))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(ID.toString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void delete_removesExistingUser() {
        when(userRepository.findById(ID)).thenReturn(Optional.of(new User()));

        service.delete(ID);

        verify(userRepository).deleteById(ID);
    }

    @Test
    void delete_unknownUser() {
        when(userRepository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(ID)).isInstanceOf(EntityNotFoundException.class);
        verify(userRepository, never()).deleteById(any());
    }
}
