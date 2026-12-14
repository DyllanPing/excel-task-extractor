package com.unicom.video_server.service;

import com.unicom.handler.ServiceException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** 仅协调 P05 回收任务；旧绑定、配置和解绑入口不参与此锁。 */
@Service
public class ResourceExpiryLockService {
    @Resource
    private DataSource dataSource;

    public void withDeviceLock(Long equipmentId, Runnable operation) {
        // 独立连接持有会话锁，外部请求期间不占用本地事务。
        try (Connection connection = dataSource.getConnection()) {
            if (!execute(connection, "SELECT GET_LOCK(?, 0)", equipmentId)) {
                return;
            }
            try {
                operation.run();
            } finally {
                // 释放失败必须关闭物理连接，不能把仍持锁的连接放回池中。
                boolean released = false;
                try {
                    released = execute(connection, "SELECT RELEASE_LOCK(?)", equipmentId);
                } finally {
                    if (!released) {
                        connection.abort(Runnable::run);
                    }
                }
            }
        } catch (SQLException e) {
            throw new ServiceException("到期回收任务协调失败");
        }
    }

    private boolean execute(Connection connection, String sql, Long equipmentId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "cbss:resource-expiry:" + equipmentId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) == 1 && !result.wasNull();
            }
        }
    }
}
