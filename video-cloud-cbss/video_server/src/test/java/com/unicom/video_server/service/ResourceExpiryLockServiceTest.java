package com.unicom.video_server.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ResourceExpiryLockServiceTest {
    private final ResourceExpiryLockService locks = new ResourceExpiryLockService();
    private final DataSource dataSource = mock(DataSource.class);
    private final Connection connection = mock(Connection.class);
    private final PreparedStatement acquire = mock(PreparedStatement.class);
    private final PreparedStatement release = mock(PreparedStatement.class);
    private final ResultSet acquired = mock(ResultSet.class);
    private final ResultSet released = mock(ResultSet.class);
    private final Runnable operation = mock(Runnable.class);

    @BeforeEach void setup() throws Exception {
        ResourceExpiryServiceTest.inject(locks, "dataSource", dataSource);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement("SELECT GET_LOCK(?, 0)")).thenReturn(acquire);
        when(connection.prepareStatement("SELECT RELEASE_LOCK(?)")).thenReturn(release);
        when(acquire.executeQuery()).thenReturn(acquired);
        when(release.executeQuery()).thenReturn(released);
        when(acquired.next()).thenReturn(true);
        when(released.next()).thenReturn(true);
        when(acquired.getInt(1)).thenReturn(1);
        when(released.getInt(1)).thenReturn(1);
    }

    @Test void holdsTaskLockUntilWorkFinishes() throws Exception {
        locks.withDeviceLock(201L, operation);
        org.mockito.InOrder order = inOrder(acquire, operation, release, connection);
        order.verify(acquire).setString(1, "cbss:resource-expiry:201");
        order.verify(acquire).executeQuery();
        order.verify(operation).run();
        order.verify(release).executeQuery();
        order.verify(connection).close();
    }

    @Test void contentionSkipsWorkWithoutBlockingOrReleasingAnotherOwner() throws Exception {
        when(acquired.getInt(1)).thenReturn(0);
        locks.withDeviceLock(201L, operation);
        verifyNoInteractions(operation, release);
        verify(connection).close();
    }

    @Test void nullLockResultCannotRunWork() throws Exception {
        when(acquired.wasNull()).thenReturn(true);
        locks.withDeviceLock(201L, operation);
        verifyNoInteractions(operation, release);
    }

    @Test void workFailureStillReleasesConnection() throws Exception {
        doThrow(new IllegalStateException("P05-test")).when(operation).run();
        assertThrows(IllegalStateException.class, () -> locks.withDeviceLock(201L, operation));
        verify(release).executeQuery();
        verify(connection).close();
    }

    @Test void releaseFailureAbortsPhysicalConnection() throws Exception {
        when(release.executeQuery()).thenThrow(new SQLException("P05-test"));
        assertThrows(com.unicom.handler.ServiceException.class, () -> locks.withDeviceLock(201L, operation));
        verify(connection).abort(any());
        verify(connection).close();
    }
}
