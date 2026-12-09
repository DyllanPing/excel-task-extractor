package com.unicom.video_server.service.impl;

import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.config.JasyptConfig;
import org.jasypt.encryption.StringEncryptor;
import org.yaml.snakeyaml.Yaml;
import java.io.InputStream;
import java.sql.*;
import java.util.Map;

/** Read-only prerequisite probe; never reads passwords, tokens or decrypted usernames. */
public class AnnouncementDatabaseProbe {
    @SuppressWarnings("unchecked")
    public static Connection openReadOnlyConnection() throws Exception {
        Map<String, Object> yaml;
        try (InputStream input = AnnouncementDatabaseProbe.class.getClassLoader().getResourceAsStream("application.yml")) {
            yaml = new Yaml().load(input);
        }
        Map<String, Object> spring = (Map<String, Object>) yaml.get("spring");
        Map<String, Object> datasource = (Map<String, Object>) spring.get("datasource");
        StringEncryptor encryptor = new JasyptConfig().stringEncryptor();
        String url = String.valueOf(datasource.get("url"));
        String username = decrypt(String.valueOf(datasource.get("username")), encryptor);
        String password = decrypt(String.valueOf(datasource.get("password")), encryptor);
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection connection = DriverManager.getConnection(url + "&connectTimeout=5000&socketTimeout=10000", username, password);
        connection.setReadOnly(true);
        return connection;
    }

    public static void main(String[] args) throws Exception {
        try (Connection connection = openReadOnlyConnection()) {
            connection.setAutoCommit(false);
            System.out.println("configuredSchema=" + connection.getCatalog());
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA=? AND TABLE_NAME IN ('announcement','announcement_confirmation','announcement_carousel_setting') ORDER BY TABLE_NAME")) {
                query.setString(1, connection.getCatalog());
                try (ResultSet rows = query.executeQuery()) {
                    int count = 0;
                    while (rows.next()) { System.out.println("table=" + rows.getString(1)); count++; }
                    System.out.println("P10TableCount=" + count);
                }
            }
            if (args.length == 1 && "p10-state".equals(args[0])) {
                try (PreparedStatement query = connection.prepareStatement(
                        "SELECT TABLE_NAME,TABLE_COMMENT FROM information_schema.TABLES WHERE TABLE_SCHEMA=? AND TABLE_NAME IN ('announcement','announcement_confirmation','announcement_carousel_setting') ORDER BY TABLE_NAME")) {
                    query.setString(1, connection.getCatalog());
                    try (ResultSet rows = query.executeQuery()) {
                        while (rows.next()) System.out.println("comment=" + rows.getString(1) + ":" + rows.getString(2));
                    }
                }
                try (PreparedStatement query = connection.prepareStatement(
                        "SELECT TABLE_NAME,INDEX_NAME,NON_UNIQUE,COLUMN_NAME,SEQ_IN_INDEX FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=? AND TABLE_NAME IN ('announcement','announcement_confirmation','announcement_carousel_setting') ORDER BY TABLE_NAME,INDEX_NAME,SEQ_IN_INDEX")) {
                    query.setString(1, connection.getCatalog());
                    try (ResultSet rows = query.executeQuery()) {
                        while (rows.next()) System.out.println("index=" + rows.getString(1) + ":" + rows.getString(2)
                                + ":nonUnique=" + rows.getInt(3) + ":" + rows.getString(4) + ":position=" + rows.getInt(5));
                    }
                }
                for (String table : new String[]{"announcement", "announcement_confirmation"}) {
                    try (PreparedStatement query = connection.prepareStatement(
                            "SELECT COUNT(1) FROM " + table + " WHERE version LIKE ?")) {
                        query.setString(1, "TEST-P10-20261013%");
                        try (ResultSet rows = query.executeQuery()) {
                            rows.next(); System.out.println("testRows=" + table + ":" + rows.getLong(1));
                        }
                    }
                }
                try (PreparedStatement query = connection.prepareStatement(
                        "SELECT id,enabled,update_user,update_time FROM announcement_carousel_setting WHERE id=1");
                     ResultSet rows = query.executeQuery()) {
                    while (rows.next()) System.out.println("carousel=" + rows.getInt(1) + ":enabled=" + rows.getBoolean(2)
                            + ":operator=" + rows.getObject(3) + ":updated=" + rows.getTimestamp(4));
                }
                connection.rollback();
                return;
            }
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT id, is_city_account, delete_status FROM sys_user WHERE delete_status=0 AND username=? LIMIT 1")) {
                query.setString(1, AesEncryptUtil.aesEncrypt("admin"));
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) System.out.println("adminId=" + rows.getLong(1) + " deleted=" + rows.getBoolean(3));
                }
            }
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT id, is_city_account FROM sys_user WHERE delete_status=0 AND username<>? ORDER BY id LIMIT 3")) {
                query.setString(1, AesEncryptUtil.aesEncrypt("admin"));
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) System.out.println("candidateId=" + rows.getLong(1) + " cityFlag=" + rows.getInt(2));
                }
            }
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT id FROM sys_user WHERE delete_status=0 AND (is_city_account IS NULL OR is_city_account=0) AND username<>? ORDER BY id LIMIT 2")) {
                query.setString(1, AesEncryptUtil.aesEncrypt("admin"));
                try (ResultSet rows = query.executeQuery()) {
                    while (rows.next()) System.out.println("ordinaryId=" + rows.getLong(1));
                }
            }
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT id, is_city_account FROM sys_user WHERE delete_status=0 AND is_city_account IN (1,2) ORDER BY id LIMIT 1");
                 ResultSet rows = query.executeQuery()) {
                while (rows.next()) System.out.println("managementId=" + rows.getLong(1) + " cityFlag=" + rows.getInt(2));
            }
            connection.rollback();
        }
    }

    private static String decrypt(String value, StringEncryptor encryptor) {
        return value.startsWith("ENC(") && value.endsWith(")")
                ? encryptor.decrypt(value.substring(4, value.length() - 1)) : value;
    }
}
