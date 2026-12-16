package com.unicom.video_server.service.impl;

import java.sql.*;

/** 仅查询结构和聚合数据，不输出账号、设备凭证或修改业务记录。 */
public class DeviceShareDatabaseProbe {
    public static void main(String[] args) throws Exception {
        try (Connection connection = AnnouncementDatabaseProbe.openReadOnlyConnection()) {
            connection.setAutoCommit(false);
            query(connection, "SELECT TABLE_NAME,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_DEFAULT "
                    + "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN "
                    + "('equipment_camera','enterprise_device_shares','enterprise','store','store_device_relation','sys_user') "
                    + "AND (TABLE_NAME='enterprise_device_shares' OR COLUMN_NAME IN "
                    + "('id','user_id','enterprise_id','status','delete_status','share_status','share_token','area_code','region_id')) "
                    + "ORDER BY TABLE_NAME,ORDINAL_POSITION");
            query(connection, "SELECT TABLE_NAME,INDEX_NAME,NON_UNIQUE,COLUMN_NAME,SEQ_IN_INDEX "
                    + "FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() "
                    + "AND TABLE_NAME='enterprise_device_shares' ORDER BY INDEX_NAME,SEQ_IN_INDEX");
            try (ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), null,
                    "enterprise_device_shares", new String[]{"TABLE"})) {
                if (tables.next()) {
                    query(connection, "SELECT COUNT(1) AS share_rows,SUM(view_number) AS cumulative_views "
                            + "FROM enterprise_device_shares");
                } else System.out.println("enterprise_device_shares=ABSENT");
            }
            connection.rollback();
        }
    }
    private static void query(Connection connection, String sql) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                StringBuilder line = new StringBuilder();
                for (int i = 1; i <= rows.getMetaData().getColumnCount(); i++) {
                    if (i > 1) line.append(" | ");
                    line.append(rows.getMetaData().getColumnLabel(i)).append('=').append(rows.getString(i));
                }
                System.out.println(line);
            }
        }
    }
}
