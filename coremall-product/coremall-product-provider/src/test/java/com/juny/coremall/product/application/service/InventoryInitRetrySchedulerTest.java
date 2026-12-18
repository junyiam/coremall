package com.juny.coremall.product.application.service;

import com.juny.coremall.product.application.port.InventoryInitTaskRepository;
import com.juny.coremall.product.application.port.InventoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryInitRetrySchedulerTest {

    @Mock InventoryInitTaskRepository taskRepository;
    @Mock InventoryPort inventoryPort;

    @InjectMocks InventoryInitRetryScheduler scheduler;

    @Test
    void success_should_mark_task_success() {
        InventoryInitTaskRepository.Task task =
                new InventoryInitTaskRepository.Task(1L, 11L, 10, 0L, 0);
        when(taskRepository.findPending(100)).thenReturn(List.of(task));

        scheduler.retryPendingTasks();

        verify(inventoryPort).initializeStock(11L, 10, 0L);
        verify(taskRepository).markSuccess(11L);
        verify(taskRepository, never()).markFailure(anyLong(), anyString(), any());
    }

    @Test
    void failure_should_schedule_retry() {
        InventoryInitTaskRepository.Task task =
                new InventoryInitTaskRepository.Task(1L, 11L, 10, 0L, 0);
        when(taskRepository.findPending(100)).thenReturn(List.of(task));
        doThrow(new IllegalStateException("inventory down"))
                .when(inventoryPort).initializeStock(11L, 10, 0L);

        scheduler.retryPendingTasks();

        verify(taskRepository).markFailure(eq(11L), anyString(), any(LocalDateTime.class));
        verify(taskRepository, never()).markSuccess(anyLong());
    }
}
