-- Review and execute against the approved target database; not executed by this task.
CREATE TABLE announcement (
    id BIGINT NOT NULL PRIMARY KEY,
    version VARCHAR(50) COLLATE utf8mb4_bin NOT NULL,
    release_date DATE NOT NULL,
    summary VARCHAR(500) NOT NULL,
    content MEDIUMTEXT NOT NULL,
    publish_status VARCHAR(20) NOT NULL DEFAULT 'draft',
    public_preview_enabled TINYINT NOT NULL DEFAULT 0,
    preview_start_time DATETIME NOT NULL,
    create_user BIGINT NOT NULL,
    create_time DATETIME NOT NULL,
    update_user BIGINT NOT NULL,
    update_time DATETIME NOT NULL,
    UNIQUE KEY uk_announcement_version (version),
    KEY idx_published_date (publish_status, release_date, id),
    KEY idx_preview_time (publish_status, public_preview_enabled, preview_start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='版本公告';

CREATE TABLE announcement_confirmation (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    version VARCHAR(50) COLLATE utf8mb4_bin NOT NULL,
    confirm_time DATETIME NOT NULL,
    UNIQUE KEY uk_user_version (user_id, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户版本公告确认记录';

CREATE TABLE announcement_carousel_setting (
    id TINYINT NOT NULL PRIMARY KEY,
    enabled TINYINT NOT NULL DEFAULT 0,
    update_user BIGINT NULL,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告全局轮播开关';
INSERT INTO announcement_carousel_setting(id, enabled) VALUES (1, 0);
