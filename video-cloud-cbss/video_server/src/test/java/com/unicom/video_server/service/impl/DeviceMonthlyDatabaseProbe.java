package com.unicom.video_server.service.impl;

import java.sql.*;

/** Read-only schema and ownership checks; no credentials or decrypted account names are printed. */
public class DeviceMonthlyDatabaseProbe {
    public static void main(String[] args) throws Exception {
        try (Connection connection = AnnouncementDatabaseProbe.openReadOnlyConnection()) {
            connection.setAutoCommit(false);
            System.out.println("schema=" + connection.getCatalog());
            query(connection, "SELECT COUNT(1) AS duplicated_devices,MAX(license_count) AS max_distinct_licenses FROM "
                    + "(SELECT internal_device_id,COUNT(DISTINCT lic_no) AS license_count FROM mclz_device_push_mapping "
                    + "WHERE platform_type='00' AND is_deleted=0 GROUP BY internal_device_id HAVING COUNT(1)>1) d");
            query(connection, "SELECT TABLE_NAME,INDEX_NAME,NON_UNIQUE,GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) "
                    + "FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN "
                    + "('enterprise','inspection_record','work_order','device_resource','mclz_device_push_mapping') "
                    + "GROUP BY TABLE_NAME,INDEX_NAME,NON_UNIQUE ORDER BY TABLE_NAME,INDEX_NAME");
            query(connection, "SELECT COUNT(1) AS duplicated_admin_accounts FROM "
                    + "(SELECT admin_user_id FROM enterprise WHERE delete_status=0 GROUP BY admin_user_id HAVING COUNT(1)>1) d");
            query(connection, "SELECT COUNT(1) AS transferred_enterprises FROM enterprise WHERE delete_status=0 AND id<>admin_user_id");
            query(connection, "SELECT COLUMN_NAME,DATA_TYPE FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() "
                    + "AND TABLE_NAME='inspection_record' AND COLUMN_NAME IN ('equipment_id','equipment_name','create_time','status') ORDER BY COLUMN_NAME");
            connection.rollback();
        }
    }
    private static void query(Connection connection, String sql) throws Exception {
        try (PreparedStatement query = connection.prepareStatement(sql); ResultSet rows = query.executeQuery()) {
            ResultSetMetaData meta = rows.getMetaData();
            while (rows.next()) {
                StringBuilder output = new StringBuilder();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    if (i > 1) output.append(" | ");
                    output.append(meta.getColumnLabel(i)).append('=').append(rows.getString(i));
                }
                System.out.println(output);
            }
        }
    }
}
