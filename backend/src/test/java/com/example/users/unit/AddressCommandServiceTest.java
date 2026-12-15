package com.example.users.unit;

import com.example.users.application.command.AddAddressCommand;
import com.example.users.application.command.AddressCommandService;
import com.example.users.application.command.UpdateAddressCommand;
import com.example.users.domain.model.Address;
import com.example.users.domain.model.User;
import com.example.users.domain.repository.AddressRepository;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddressCommandServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID OTHER_USER_ID = UUID.randomUUID();
    private static final UUID ADDRESS_ID = UUID.randomUUID();

    private final User user = User.builder().id(USER_ID).build();
    private final Address existing = Address.builder().id(ADDRESS_ID).street("Old St").user(user).build();

    @Mock
    AddressRepository addressRepository;

    @Mock
    UserRepository userRepository;

    @InjectMocks
    AddressCommandService service;

    @Test
    void add_savesAddressForUser() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(addressRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        Address address = service.add(new AddAddressCommand(USER_ID, "Main St", "City", "US", "12345"));

        assertThat(address)
                .extracting(Address::getStreet, Address::getCity, Address::getCountry, Address::getZip, Address::getUser)
                .containsExactly("Main St", "City", "US", "12345", user);
    }

    @Test
    void add_unknownUser() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.add(new AddAddressCommand(USER_ID, "a", "b", "c", "d")))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(USER_ID.toString());
        verifyNoInteractions(addressRepository);
    }

    @Test
    void update_changesExistingAddress() {
        when(addressRepository.findById(ADDRESS_ID)).thenReturn(Optional.of(existing));
        when(addressRepository.save(existing)).thenReturn(existing);

        Address address = service.update(new UpdateAddressCommand(ADDRESS_ID, USER_ID, "New St", "City", "CA", "99999"));

        assertThat(address)
                .extracting(Address::getStreet, Address::getCity, Address::getCountry, Address::getZip)
                .containsExactly("New St", "City", "CA", "99999");
    }

    @Test
    void update_unknownAddress() {
        when(addressRepository.findById(ADDRESS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(new UpdateAddressCommand(ADDRESS_ID, USER_ID, "a", "b", "c", "d")))
                .isInstanceOf(EntityNotFoundException.class);
        verify(addressRepository, never()).save(any());
    }

    @Test
    void update_addressOfAnotherUser() {
        when(addressRepository.findById(ADDRESS_ID)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.update(new UpdateAddressCommand(ADDRESS_ID, OTHER_USER_ID, "a", "b", "c", "d")))
                .isInstanceOf(EntityNotFoundException.class);
        assertThat(existing.getStreet()).isEqualTo("Old St");
        verify(addressRepository, never()).save(any());
    }

    @Test
    void delete_removesExistingAddress() {
        when(addressRepository.findById(ADDRESS_ID)).thenReturn(Optional.of(existing));

        service.delete(USER_ID, ADDRESS_ID);

        verify(addressRepository).deleteById(ADDRESS_ID);
    }

    @Test
    void delete_unknownAddress() {
        when(addressRepository.findById(ADDRESS_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(USER_ID, ADDRESS_ID)).isInstanceOf(EntityNotFoundException.class);
        verify(addressRepository, never()).deleteById(any());
    }

    @Test
    void delete_addressOfAnotherUser() {
        when(addressRepository.findById(ADDRESS_ID)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.delete(OTHER_USER_ID, ADDRESS_ID)).isInstanceOf(EntityNotFoundException.class);
        verify(addressRepository, never()).deleteById(any());
    }
}
