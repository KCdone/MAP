package service;

import domain.CererePrietenie;
import domain.Friendship;
import domain.StatusCerere;
import domain.Tuple;
import domain.User;
import exceptions.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.Repository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests for CererePrietenieService with the repositories replaced by Mockito mocks;
 * the database is never used.
 */
@ExtendWith(MockitoExtension.class)
class CererePrietenieServiceTest {

    @Mock
    private Repository<Long, User> userRepo;
    @Mock
    private Repository<Tuple<Long, Long>, Friendship> friendshipRepo;
    @Mock
    private Repository<Long, CererePrietenie> friendRequestRepo;

    private CererePrietenieService service;
    private User ana;
    private User bob;

    @BeforeEach
    void setUp() {
        service = new CererePrietenieService(userRepo, friendshipRepo, friendRequestRepo);
        ana = new User(1L, "ana", "Ana", "Pop", "ana@test.com");
        bob = new User(2L, "bob", "Bob", "Ionescu", "bob@test.com");
    }

    @Test
    void sendFriendRequest_toSelf_throws() {
        when(userRepo.findOne(1L)).thenReturn(ana);

        assertThrows(ValidationException.class, () -> service.sendFriendRequest(1L, 1L));
    }

    @Test
    void sendFriendRequest_duplicatePending_throws() {
        when(userRepo.findOne(1L)).thenReturn(ana);
        when(userRepo.findOne(2L)).thenReturn(bob);
        when(friendshipRepo.findOne(any())).thenReturn(null);
        CererePrietenie existing = new CererePrietenie(1L, 2L, StatusCerere.PENDING, LocalDateTime.now());
        when(friendRequestRepo.findAll()).thenReturn(List.of(existing));

        assertThrows(ValidationException.class, () -> service.sendFriendRequest(1L, 2L));
    }

    @Test
    void respondToFriendRequest_accept_setsApprovedAndSavesFriendship() {
        CererePrietenie request = new CererePrietenie(1L, 2L, StatusCerere.PENDING, LocalDateTime.now());
        request.setId(10L);
        when(friendRequestRepo.findOne(10L)).thenReturn(request);
        when(userRepo.findOne(1L)).thenReturn(ana);
        when(userRepo.findOne(2L)).thenReturn(bob);

        service.respondToFriendRequest(10L, 2L, true);

        assertEquals(StatusCerere.APPROVED, request.getStatus());
        verify(friendshipRepo).save(any(Friendship.class));
    }

    @Test
    void respondToFriendRequest_reject_setsRejectedAndDoesNotSaveFriendship() {
        CererePrietenie request = new CererePrietenie(1L, 2L, StatusCerere.PENDING, LocalDateTime.now());
        request.setId(10L);
        when(friendRequestRepo.findOne(10L)).thenReturn(request);

        service.respondToFriendRequest(10L, 2L, false);

        assertEquals(StatusCerere.REJECTED, request.getStatus());
        verify(friendshipRepo, never()).save(any());
    }
}
