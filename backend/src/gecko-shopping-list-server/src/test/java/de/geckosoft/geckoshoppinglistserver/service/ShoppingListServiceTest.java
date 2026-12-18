package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import de.geckosoft.geckoshoppinglistserver.repository.ShoppingListRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingListServiceTest {

    @Mock
    private ShoppingListRepository shoppingListRepository;

    @Captor
    private ArgumentCaptor<ShoppingList> listArgumentCaptor;

    private ShoppingListService shoppingListService;

    @BeforeEach
    void setUp() {
        shoppingListService = new ShoppingListService(shoppingListRepository);
    }

    @Test
    void createUsesClientId() {
        UUID clientId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        when(shoppingListRepository.save(any(ShoppingList.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        ShoppingList result = shoppingListService.create(clientId, "Wocheneinkauf");
        verify(shoppingListRepository).save(listArgumentCaptor.capture());
        assertThat(listArgumentCaptor.getValue().getId()).isEqualTo(clientId);
        assertThat(result.getId()).isEqualTo(clientId);
        assertThat(result.getName()).isEqualTo("Wocheneinkauf");
    }

    @Test
    void concurrentCreatesWaitAndReturnTheSameList() throws Exception {
        UUID id = UUID.randomUUID();

        CountDownLatch firstLookupStarted = new CountDownLatch(1);
        CountDownLatch releaseFirstLookup = new CountDownLatch(1);
        CountDownLatch secondCallStarted = new CountDownLatch(1);

        AtomicInteger lookups = new AtomicInteger();
        AtomicReference<ShoppingList> savedList = new AtomicReference<>();

        when(shoppingListRepository.findById(id)).thenAnswer(invocation -> {
            if (lookups.incrementAndGet() == 1) {
                firstLookupStarted.countDown();

                if (!releaseFirstLookup.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to release lookup");
                }
            }

            return Optional.ofNullable(savedList.get());
        });

        when(shoppingListRepository.save(any(ShoppingList.class)))
                .thenAnswer(invocation -> {
                    ShoppingList list = invocation.getArgument(0);
                    savedList.set(list);
                    return list;
                });

        var executor = Executors.newFixedThreadPool(2);

        try {
            var first = executor.submit(
                    () -> shoppingListService.create(id, "Wocheneinkauf"));

            assertThat(firstLookupStarted.await(5, TimeUnit.SECONDS)).isTrue();

            var second = executor.submit(() -> {
                secondCallStarted.countDown();
                return shoppingListService.create(id, "Wocheneinkauf");
            });

            assertThat(secondCallStarted.await(5, TimeUnit.SECONDS)).isTrue();

            // Die zweite Anlage darf nicht fertig werden, während die erste wartet.
            assertThatThrownBy(() -> second.get(200, TimeUnit.MILLISECONDS))
                    .isInstanceOf(TimeoutException.class);

            releaseFirstLookup.countDown();

            ShoppingList firstResult = first.get(5, TimeUnit.SECONDS);
            ShoppingList secondResult = second.get(5, TimeUnit.SECONDS);

            assertThat(secondResult).isSameAs(firstResult);
            verify(shoppingListRepository, times(1)).save(any(ShoppingList.class));
        } finally {
            releaseFirstLookup.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void rejectsMissingId() {
        assertThatThrownBy(() -> shoppingListService.create(null, "Wocheneinkauf"))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(shoppingListRepository);
    }
}