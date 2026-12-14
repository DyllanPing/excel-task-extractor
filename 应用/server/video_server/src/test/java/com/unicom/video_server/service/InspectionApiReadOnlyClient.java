package com.unicom.video_server.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.unicom.utils.RSAEncrypt;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/** Uses credentials from process environment; never prints passwords or tokens. */
public class InspectionApiReadOnlyClient {
    private static String token;

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "encode-test-user".equals(args[0])) {
            System.out.println(com.unicom.utils.AesEncryptUtil.aesEncrypt(System.getenv("API_TEST_NEW_USER")));
            return;
        }
        JSONObject login = new JSONObject();
        login.put("username", RSAEncrypt.encrypt(System.getenv("API_TEST_USER"), RSAEncrypt.FONT_PUBLIC_KEY));
        login.put("password", RSAEncrypt.encrypt(System.getenv("API_TEST_PASSWORD"), RSAEncrypt.FONT_PUBLIC_KEY));
        login.put("key", System.getenv("API_TEST_CAPTCHA_KEY"));
        login.put("captcha", System.getenv("API_TEST_CAPTCHA"));
        JSONObject response = request("POST", "/login/loginCaptcha", login);
        if (response.getIntValue("code") != 200 || response.getString("data") == null) return;
        token = response.getString("data");
        JSONObject identities = request("GET", "/identity/list", null);
        JSONArray roles = identities.getJSONArray("data");
        if (roles == null || roles.isEmpty()) return;
        JSONObject selected = roles.getJSONObject(0);
        System.out.println("role=" + selected.getString("inspectionRole")
                + " enterpriseId=" + selected.getString("enterpriseId")
                + " userId=" + selected.getString("userId"));
        JSONObject switchBody = new JSONObject(); switchBody.put("roleRecordId", selected.get("id"));
        request("POST", "/identity/switch", switchBody);
        if (args.length == 1 && "create-inspector".equals(args[0])) {
            JSONObject inspector = new JSONObject();
            inspector.put("phone", System.getenv("API_TEST_NEW_USER"));
            inspector.put("realName", "codex-api-p01p03-20261012");
            inspector.put("password", System.getenv("API_TEST_NEW_PASSWORD"));
            JSONObject saved = request("POST", "/inspectionUser/saveInspector", inspector);
            if (saved.getIntValue("code") == 200) {
                JSONObject role = saved.getJSONObject("data");
                System.out.println("created roleId=" + role.get("id") + " userId=" + role.get("userId")
                        + " enterpriseId=" + role.get("enterpriseId") + " role=" + role.get("inspectionRole"));
            }
            return;
        }
        request("GET", "/inspectionTemplate/list", null);
        request("GET", "/store/pageInspectionCameras?pageNum=1&pageSize=2", null);
        request("GET", "/inspectionRecord/page?pageNum=1&pageSize=2", null);
        request("GET", "/inspectionPhoto/page?pageNum=1&pageSize=2", null);
        request("GET", "/inspection/remote/template?storeId=2081630682674036738&equipmentId=1839142388470730754", null);
        request("GET", "/inspection/onsite/template?storeId=2081630682674036738&equipmentId=1839142388470730754", null);
        request("GET", "/inspection/remote/template?storeId=2081631404715081730", null);
        request("GET", "/inspectionTemplate/getCameraItems?storeId=2084449835825467394&equipmentId=1872105601463418881", null);
        if (args.length == 1 && "p01-crud".equals(args[0])) {
            runP01Crud();
        }
    }

    private static void runP01Crud() throws Exception {
        JSONObject template = new JSONObject(); template.put("name", "codex-api-p01-20261012"); template.put("industry", "test");
        JSONObject saved = request("POST", "/inspectionTemplate/save", template);
        requireCode(saved, 200, "save template");
        Long templateId = saved.getJSONObject("data").getLong("id");
        JSONObject category = new JSONObject(); category.put("templateId", templateId); category.put("name", "codex-category"); category.put("sortOrder", 1);
        JSONObject categoryResult = request("POST", "/inspectionTemplate/category/save", category);
        requireCode(categoryResult, 200, "save category");
        Long categoryId = categoryResult.getJSONObject("data").getLong("id");
        JSONObject item = new JSONObject(); item.put("categoryId", categoryId); item.put("name", "codex-item"); item.put("standard", "codex"); item.put("score", 999); item.put("sortOrder", 1);
        JSONObject itemResult = request("POST", "/inspectionTemplate/item/save", item);
        requireCode(itemResult, 200, "save item");
        Integer score = itemResult.getJSONObject("data").getInteger("score");
        if (score == null || score == 999) throw new IllegalStateException("server accepted client score: " + score);
        JSONObject detail = request("GET", "/inspectionTemplate/detail?id=" + templateId, null);
        requireCode(detail, 200, "detail template");
        requireCode(request("DELETE", "/inspectionTemplate/item/delete?id=" + itemResult.getJSONObject("data").getLong("id"), null), 200, "delete item");
        requireCode(request("DELETE", "/inspectionTemplate/category/delete?id=" + categoryId, null), 200, "delete category");
        requireCode(request("DELETE", "/inspectionTemplate/delete?id=" + templateId, null), 200, "delete template");
        System.out.println("P01 CRUD ASSERTIONS PASS templateId=" + templateId + " categoryId=" + categoryId);
    }

    private static void requireCode(JSONObject result, int expected, String operation) {
        if (result.getIntValue("code") != expected) throw new IllegalStateException(operation + " code=" + result.get("code"));
    }

    private static JSONObject request(String method, String path, JSONObject body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL("http://127.0.0.1:9900" + path).openConnection();
        connection.setConnectTimeout(5000); connection.setReadTimeout(20000);
        connection.setRequestMethod(method);
        if (token != null) connection.setRequestProperty("authToken", token);
        if (body != null) {
            connection.setRequestProperty("Content-Type", "application/json"); connection.setDoOutput(true);
            try (OutputStream output = connection.getOutputStream()) { output.write(body.toJSONString().getBytes(StandardCharsets.UTF_8)); }
        }
        int http = connection.getResponseCode();
        InputStream stream = http >= 400 ? connection.getErrorStream() : connection.getInputStream();
        StringBuilder text = new StringBuilder();
        if (stream != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line; while ((line = reader.readLine()) != null) text.append(line);
        }
        connection.disconnect();
        JSONObject result = JSON.parseObject(text.toString());
        System.out.println(method + " " + path + " HTTP=" + http + " code=" + result.get("code")
                + " message=" + result.getString("message"));
        if (result.getIntValue("code") == 200 && result.get("data") instanceof JSONObject
                && path.contains("/page")) {
            JSONObject page = result.getJSONObject("data");
            System.out.println("total=" + page.get("total"));
            JSONArray rows = page.getJSONArray("records");
            if (rows != null) for (int i = 0; i < rows.size(); i++) {
                JSONObject row = rows.getJSONObject(i);
                System.out.println("id=" + row.get("id") + " storeId=" + row.get("storeId")
                        + " equipmentId=" + row.get("equipmentId"));
            }
        }
        return result;
    }
}
