package com.unicom.video_server.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.unicom.utils.RSAEncrypt;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.YearMonth;
import java.util.*;

/** Explicit manual acceptance entry point. Business requests are read-only; normal login and identity switch are allowed. */
public class DeviceMonthlyApiAcceptance {
    private static String token;
    private static final Path CHALLENGE = Paths.get("video_server/target/p04-p07-captcha.json");

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "captcha".equals(args[0])) {
            JSONObject challenge = json("GET", "/login/captcha", null).getJSONObject("data");
            Files.write(CHALLENGE, challenge.toJSONString().getBytes(StandardCharsets.UTF_8));
            String image = challenge.getString("image");
            if (image == null) image = challenge.getString("base64");
            java.awt.image.BufferedImage original = javax.imageio.ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(image.substring(image.indexOf(',') + 1))));
            java.awt.image.BufferedImage scaled = new java.awt.image.BufferedImage(520, 192, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics graphics = scaled.getGraphics(); graphics.drawImage(original, 0, 0, 520, 192, null); graphics.dispose();
            javax.imageio.ImageIO.write(scaled, "png", Paths.get("video_server/target/p04-p07-captcha.png").toFile());
            System.out.println("captchaReady=true"); return;
        }
        JSONObject challenge = JSON.parseObject(new String(Files.readAllBytes(CHALLENGE), StandardCharsets.UTF_8));
        JSONObject login = new JSONObject();
        login.put("username", RSAEncrypt.encrypt(System.getenv("API_TEST_USER"), RSAEncrypt.FONT_PUBLIC_KEY));
        login.put("password", RSAEncrypt.encrypt(System.getenv("API_TEST_PASSWORD"), RSAEncrypt.FONT_PUBLIC_KEY));
        login.put("key", challenge.get("key")); login.put("captcha", System.getenv("API_TEST_CAPTCHA"));
        JSONObject authenticated = json("POST", "/login/loginCaptcha", login);
        require(authenticated.getIntValue("code") == 200, "login"); token = authenticated.getString("data");
        JSONObject info = json("GET", "/login/getInfo", null).getJSONObject("data");
        JSONObject deviceQuery = new JSONObject(); deviceQuery.put("pageNum", 1); deviceQuery.put("pageSize", 100);
        JSONObject devices = json("POST", "/admin/pageDevice", deviceQuery);
        if (devices.getIntValue("code") == 200) { verifyProductOptions(); verifyDevices(devices, deviceQuery); verifyRegion(info, devices); }
        JSONObject invalid = new JSONObject(deviceQuery); invalid.put("resourceTypeIds", Arrays.asList(-1));
        require(json("POST", "/admin/pageDevice", invalid).getIntValue("code") != 200, "invalid product ID rejected");
        JSONObject identities = json("GET", "/identity/list", null);
        JSONArray roles = identities.getJSONArray("data");
        if (roles != null) for (int i = 0; i < roles.size(); i++) {
            JSONObject role = roles.getJSONObject(i);
            JSONObject body = new JSONObject(); body.put("roleRecordId", role.get("id"));
            if (json("POST", "/identity/switch", body).getIntValue("code") != 200) continue;
            System.out.println("role=" + role.getString("inspectionRole") + " enterpriseId=" + role.get("enterpriseId"));
            String before = recordState(role.getString("enterpriseId"));
            JSONObject monthly = json("GET", "/inspectionRecord/pageStoreMonthly?month=2026-10&pageNum=1&pageSize=100", null);
            if (monthly.getIntValue("code") == 200) verifyMonthly(monthly, role);
            require(json("GET", "/inspectionRecord/pageStoreMonthly?month=2026-13", null).getIntValue("code") != 200, "invalid month rejected");
            verifyHistoryAndForeignStore(role);
            require(before.equals(recordState(role.getString("enterpriseId"))), "record counts/sums/deletion unchanged");
        }
        System.out.println("readOnlyAcceptanceFinished=true");
    }

    private static void verifyProductOptions() throws Exception {
        JSONObject response = json("GET", "/admin/resourceInfoDict", null);
        require(response.getIntValue("code") == 200, "product options response");
        JSONArray options = response.getJSONObject("data").getJSONArray("productTypes");
        require(options != null, "product options field");
        Set<Integer> expected = new HashSet<>();
        try (Connection db = AnnouncementDatabaseProbe.openReadOnlyConnection();
             PreparedStatement sql = db.prepareStatement("SELECT id FROM resource_package_type WHERE delete_status=0 AND id>=0 ORDER BY id LIMIT 1000");
             ResultSet rows = sql.executeQuery()) {
            while (rows.next()) expected.add(rows.getInt(1));
        }
        Set<Integer> actual = new HashSet<>();
        for (Object item : options) {
            JSONObject option = (JSONObject) item;
            require(actual.add(option.getInteger("id")) && option.getString("name") != null, "unique named product option");
        }
        require(expected.equals(actual), "product option IDs match active catalog");
        System.out.println("productOptionsChecked=" + options.size());
    }

    private static void verifyRegion(JSONObject info, JSONObject devices) throws Exception {
        if (info == null || info.getIntValue("isCityAccount") == 0) return;
        try (Connection db = AnnouncementDatabaseProbe.openReadOnlyConnection()) {
            db.setAutoCommit(false);
            String region;
            try (PreparedStatement sql = db.prepareStatement("SELECT region_id FROM sys_user WHERE id=? AND delete_status=0")) {
                sql.setString(1, info.getString("id"));
                try (ResultSet row = sql.executeQuery()) { require(row.next(), "actual operator"); region = row.getString(1); }
            }
            String scope = region.length() == 6 && region.endsWith("00") ? region.substring(0, 4) : region;
            JSONArray rows = devices.getJSONObject("data").getJSONArray("records");
            for (Object value : rows) {
                JSONObject device = (JSONObject) value;
                try (PreparedStatement sql = db.prepareStatement("SELECT ec.area_code,su.region_id FROM equipment_camera ec JOIN sys_user su ON su.id=ec.user_id WHERE ec.id=?")) {
                    sql.setString(1, device.getString("id"));
                    try (ResultSet row = sql.executeQuery()) {
                        require(row.next() && row.getString(1).startsWith(scope) && row.getString(2).startsWith(scope), "device and owner in actual region");
                    }
                }
            }
            try (PreparedStatement sql = db.prepareStatement("SELECT id FROM sys_region WHERE id REGEXP '^[0-9]{4}$' AND id NOT LIKE ? AND delete_status=0 ORDER BY id LIMIT 1")) {
                sql.setString(1, scope.substring(0, 4) + "%");
                try (ResultSet row = sql.executeQuery()) {
                    if (row.next()) {
                        JSONObject filter = new JSONObject(); filter.put("pageNum", 1); filter.put("pageSize", 100); filter.put("regionId", row.getString(1));
                        JSONObject denied = json("POST", "/admin/pageDevice", filter);
                        require(denied.getIntValue("code") == 200 && denied.getJSONObject("data").getLongValue("total") == 0, "foreign region cannot override scope");
                        verifyExport(new JSONArray(), filter);
                    }
                }
            }
            System.out.println("authorizedRegionChecked=" + scope + " deviceRows=" + rows.size());
            db.rollback();
        }
    }

    private static String recordState(String enterpriseId) throws Exception {
        try (Connection db = AnnouncementDatabaseProbe.openReadOnlyConnection();
             PreparedStatement sql = db.prepareStatement("SELECT COUNT(1),COALESCE(SUM(score),0),COALESCE(SUM(total_score),0),COALESCE(SUM(delete_status),0) FROM inspection_record WHERE enterprise_id=?")) {
            sql.setString(1, enterpriseId);
            try (ResultSet row = sql.executeQuery()) { row.next(); return row.getString(1) + ":" + row.getString(2) + ":" + row.getString(3) + ":" + row.getString(4); }
        }
    }

    private static void verifyHistoryAndForeignStore(JSONObject role) throws Exception {
        JSONObject page = json("GET", "/inspectionRecord/page?pageNum=1&pageSize=2", null);
        if (page.getIntValue("code") == 200 && !page.getJSONObject("data").getJSONArray("records").isEmpty()) {
            JSONObject row = page.getJSONObject("data").getJSONArray("records").getJSONObject(0);
            JSONObject detail = json("GET", "/inspectionRecord/detail?id=" + row.getString("id"), null);
            require(detail.getIntValue("code") == 200 && Objects.equals(detail.getJSONObject("data").get("equipmentId"), row.get("equipmentId"))
                    && Objects.equals(detail.getJSONObject("data").get("equipmentName"), row.get("equipmentName")), "history snapshot detail");
            String path = "/inspectionRecord/page?pageNum=1&pageSize=100&storeId=" + row.getString("storeId");
            if (row.get("equipmentId") != null) path += "&equipmentId=" + row.getString("equipmentId");
            JSONObject filtered = json("GET", path, null); require(filtered.getIntValue("code") == 200, "history filter");
            for (Object value : filtered.getJSONObject("data").getJSONArray("records")) {
                JSONObject item = (JSONObject) value;
                require(Objects.equals(row.get("storeId"), item.get("storeId")), "same store history");
                if (row.get("equipmentId") != null) require(Objects.equals(row.get("equipmentId"), item.get("equipmentId")), "same camera history");
            }
        }
        try (Connection db = AnnouncementDatabaseProbe.openReadOnlyConnection();
             PreparedStatement sql = db.prepareStatement("SELECT id FROM store WHERE enterprise_id<>? AND delete_status=0 ORDER BY id LIMIT 1")) {
            sql.setString(1, role.getString("enterpriseId"));
            try (ResultSet foreign = sql.executeQuery()) {
                if (foreign.next()) require(json("GET", "/inspectionRecord/pageStoreMonthly?month=2026-10&storeId=" + foreign.getLong(1), null).getIntValue("code") != 200, "foreign store rejected");
            }
        }
    }

    private static void verifyDevices(JSONObject response, JSONObject query) throws Exception {
        JSONArray rows = response.getJSONObject("data").getJSONArray("records");
        Set<String> ids = new HashSet<>();
        try (Connection db = AnnouncementDatabaseProbe.openReadOnlyConnection()) {
            db.setAutoCommit(false);
            for (int i = 0; i < rows.size(); i++) {
                JSONObject row = rows.getJSONObject(i); require(ids.add(row.getString("id")), "unique device");
                try (PreparedStatement sql = db.prepareStatement("SELECT e.name FROM equipment_camera ec LEFT JOIN enterprise e ON e.id=ec.user_id AND e.delete_status=0 WHERE ec.id=?")) {
                    sql.setString(1, row.getString("id"));
                    try (ResultSet data = sql.executeQuery()) { require(data.next() && Objects.equals(data.getString(1), row.getString("enterpriseName")), "enterprise name matches database"); }
                }
            }
            db.rollback();
        }
        System.out.println("deviceRowsChecked=" + rows.size() + " total=" + response.getJSONObject("data").get("total"));
        verifyExport(rows, query);
        try (Connection db = AnnouncementDatabaseProbe.openReadOnlyConnection()) {
            db.setAutoCommit(false);
            try (PreparedStatement sql = db.prepareStatement("SELECT id FROM resource_package_type WHERE delete_status=0 AND id>=0 ORDER BY id LIMIT 2"); ResultSet types = sql.executeQuery()) {
                List<Integer> selected = new ArrayList<>(); while (types.next()) selected.add(types.getInt(1));
                if (!selected.isEmpty()) {
                    query.put("resourceTypeIds", selected); query.put("resource", "must-be-ignored");
                    JSONObject exact = json("POST", "/admin/pageDevice", query); require(exact.getIntValue("code") == 200, "exact types query");
                    JSONArray matched = exact.getJSONObject("data").getJSONArray("records");
                    String placeholders = String.join(",", Collections.nCopies(selected.size(), "?"));
                    String expectedSql = "SELECT ec.id FROM equipment_camera ec JOIN resource_package rp ON rp.id=ec.resource_id JOIN resource_package_type pt ON pt.id=rp.resource_type_id WHERE rp.resource_type=1 AND rp.delete_status=0 AND pt.delete_status=0 AND rp.resource_type_id IN (" + placeholders + ") UNION SELECT dr.equipment_id FROM device_resource dr JOIN resource_package rp ON rp.id=dr.resource_id JOIN resource_package_type pt ON pt.id=rp.resource_type_id WHERE dr.delete_status=0 AND rp.delete_status=0 AND pt.delete_status=0 AND rp.resource_type IN (2,3) AND (dr.resource_type_id=rp.resource_type_id OR (rp.resource_type=3 AND dr.resource_type_id IS NULL)) AND rp.resource_type_id IN (" + placeholders + ")";
                    Set<String> expected = new HashSet<>(); Set<String> actual = new HashSet<>();
                    try (PreparedStatement check = db.prepareStatement(expectedSql)) {
                        for (int i = 0; i < selected.size(); i++) { check.setInt(i + 1, selected.get(i)); check.setInt(i + selected.size() + 1, selected.get(i)); }
                        try (ResultSet data = check.executeQuery()) { while (data.next()) expected.add(data.getString(1)); }
                    }
                    expected.retainAll(ids);
                    for (Object value : matched) actual.add(((JSONObject) value).getString("id"));
                    require(expected.equals(actual), "exact product collection matches database");
                    verifyExport(matched, query);
                    System.out.println("exactProductTypes=" + selected + " rows=" + matched.size());
                    query.remove("resource");
                    require(exact.getJSONObject("data").getJSONArray("records").equals(json("POST", "/admin/pageDevice", query).getJSONObject("data").getJSONArray("records")), "new filter overrides legacy");
                }
            }
            db.rollback();
        }
        query.put("resourceTypeIds", Arrays.asList(Integer.MAX_VALUE)); query.put("resource", "ignored");
        JSONObject absent = json("POST", "/admin/pageDevice", query);
        require(absent.getIntValue("code") == 200 && absent.getJSONObject("data").getLongValue("total") == 0, "unknown type empty");
    }

    private static void verifyExport(JSONArray rows, JSONObject query) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:9901/admin/exportDevice").openConnection();
        connection.setRequestMethod("POST"); connection.setConnectTimeout(5000); connection.setReadTimeout(30000);
        connection.setRequestProperty("authToken", token); connection.setRequestProperty("Content-Type", "application/json"); connection.setDoOutput(true);
        try (OutputStream output = connection.getOutputStream()) { output.write(query.toJSONString().getBytes(StandardCharsets.UTF_8)); }
        require(connection.getResponseCode() == 200, "export HTTP");
        Map<String, String> expected = new HashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            JSONObject row = rows.getJSONObject(i); expected.put(row.getString("deviceId") + ":" + row.getString("channelId"), row.getString("enterpriseName"));
        }
        try (InputStream input = connection.getInputStream(); org.apache.poi.ss.usermodel.Workbook book = org.apache.poi.ss.usermodel.WorkbookFactory.create(input)) {
            org.apache.poi.ss.usermodel.Sheet sheet = book.getSheetAt(0);
            System.out.println("exportActualRows=" + sheet.getLastRowNum() + " expectedRows=" + rows.size());
            require(sheet.getLastRowNum() == rows.size(), "export count equals paged collection (fixture <=100)");
            Map<String, Integer> columns = new HashMap<>();
            for (org.apache.poi.ss.usermodel.Cell cell : sheet.getRow(0)) columns.put(cell.getStringCellValue(), cell.getColumnIndex());
            require(columns.containsKey("企业名称"), "enterprise export header");
            Set<String> seen = new HashSet<>();
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                org.apache.poi.ss.usermodel.Row row = sheet.getRow(i);
                String key = cell(row, columns.get("设备编号")) + ":" + cell(row, columns.get("通道编号"));
                require(seen.add(key) && expected.containsKey(key), "export membership and uniqueness");
                require(Objects.equals(expected.get(key) == null ? "" : expected.get(key), cell(row, columns.get("企业名称"))), "export enterprise matches list");
            }
            System.out.println("exportRowsChecked=" + sheet.getLastRowNum());
        } finally { connection.disconnect(); }
    }

    private static String cell(org.apache.poi.ss.usermodel.Row row, int column) {
        org.apache.poi.ss.usermodel.Cell cell = row.getCell(column);
        return cell == null ? "" : new org.apache.poi.ss.usermodel.DataFormatter().formatCellValue(cell);
    }

    private static void verifyMonthly(JSONObject response, JSONObject role) throws Exception {
        JSONArray rows = response.getJSONObject("data").getJSONArray("records");
        YearMonth month = YearMonth.of(2026, 10);
        String scope = "inspector".equals(role.getString("inspectionRole")) ? " AND r.inspector_id=?"
                : "store_manager".equals(role.getString("inspectionRole"))
                ? " AND EXISTS (SELECT 1 FROM work_order w WHERE w.inspection_record_id=r.id AND w.assignee_id=? AND w.delete_status=0)" : "";
        try (Connection db = AnnouncementDatabaseProbe.openReadOnlyConnection()) {
            db.setAutoCommit(false);
            for (int i = 0; i < rows.size(); i++) {
                JSONObject row = rows.getJSONObject(i);
                try (PreparedStatement sql = db.prepareStatement("SELECT COUNT(r.id),COALESCE(SUM(r.score),0),COALESCE(SUM(r.total_score),0) FROM inspection_record r WHERE r.enterprise_id=? AND r.store_id=? AND r.delete_status=0 AND r.status='completed' AND r.type IN ('remote','onsite') AND r.create_time>=? AND r.create_time<?" + scope)) {
                    sql.setString(1, role.getString("enterpriseId")); sql.setString(2, row.getString("storeId"));
                    sql.setTimestamp(3, Timestamp.valueOf(month.atDay(1).atStartOfDay())); sql.setTimestamp(4, Timestamp.valueOf(month.plusMonths(1).atDay(1).atStartOfDay()));
                    if (!scope.isEmpty()) sql.setString(5, role.getString("userId"));
                    try (ResultSet data = sql.executeQuery()) {
                        require(data.next() && data.getLong(1) == row.getLongValue("recordCount") && data.getLong(2) == row.getLongValue("scoreSum") && data.getLong(3) == row.getLongValue("totalScoreSum"), "monthly sums match database");
                        double score = data.getLong(3) > 0 ? Math.min(100, data.getLong(2) * 100.0 / data.getLong(3)) : 0;
                        double coverage = Math.min(100, data.getLong(1) * 100.0 / 8);
                        require(Math.round(score * .7 + coverage * .3) == row.getIntValue("compositeScore"), "monthly score matches");
                    }
                }
            }
            db.rollback();
        }
        long records = 0;
        for (int i = 0; i < rows.size(); i++) records += rows.getJSONObject(i).getLongValue("recordCount");
        System.out.println("monthlyRowsChecked=" + rows.size() + " total=" + response.getJSONObject("data").get("total") + " visibleRecordCount=" + records);
    }

    private static JSONObject json(String method, String path, JSONObject body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:9901" + path).openConnection();
        connection.setRequestMethod(method); connection.setConnectTimeout(5000); connection.setReadTimeout(20000);
        if (token != null) connection.setRequestProperty("authToken", token);
        if (body != null) {
            connection.setDoOutput(true); connection.setRequestProperty("Content-Type", "application/json");
            try (OutputStream output = connection.getOutputStream()) { output.write(body.toJSONString().getBytes(StandardCharsets.UTF_8)); }
        }
        int status = connection.getResponseCode();
        InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (InputStream stream = input) { byte[] buffer = new byte[4096]; int size; while ((size = stream.read(buffer)) != -1) output.write(buffer, 0, size); }
        JSONObject response = JSON.parseObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        System.out.println(method + " " + path + " HTTP=" + status + " code=" + response.get("code")
                + (response.getIntValue("code") == 200 ? "" : " message=" + response.getString("message")));
        connection.disconnect(); return response;
    }
    private static void require(boolean condition, String check) { if (!condition) throw new AssertionError(check); }
}
