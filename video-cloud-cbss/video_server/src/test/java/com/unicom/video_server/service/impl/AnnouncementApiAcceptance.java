package com.unicom.video_server.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.unicom.utils.RSAEncrypt;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

/** Real local HTTP acceptance, credentials from environment, database verification read-only. */
public class AnnouncementApiAcceptance {
    private static final String BASE = "http://localhost:9900";
    private static String prefix;
    private static Connection database;

    public static void main(String[] args) throws Exception {
        String admin = login("ADMIN");
        String city = login("CITY");
        String ordinary = login("ORDINARY");
        if (admin == null || ordinary == null) throw new IllegalStateException("Required admin/ordinary identities not authenticated");
        System.out.println("cityAuthenticated=" + (city != null));
        prefix = "TEST-P10-20261013-" + System.currentTimeMillis();
        System.out.println("testPrefix=" + prefix);
        try (Connection connection = AnnouncementDatabaseProbe.openReadOnlyConnection()) {
            database = connection;
            boolean initialCarousel = carousel();
            try {
                run(admin, city, ordinary);
            } finally {
                code(call(admin, "POST", "/announcement/setCarousel", obj("enabled", initialCarousel)), 200);
                check(carousel() == initialCarousel, "restore original global switch");
            }
        }
        System.out.println("P10 AVAILABLE IDENTITIES HTTP/DB CHECKS PASS");
    }

    private static void run(String admin, String city, String ordinary) throws Exception {
        String v1 = prefix + "-1", v2 = prefix + "-2";
        check(count("announcement", v1, null) == 0, "initial version absent");
        JSONObject draft = draft(v1, "2026-10-13");
        JSONObject saved = call(admin, "POST", "/announcement/save", draft); code(saved, 200);
        check(saved.get("data") instanceof String, "saved ID serialized as string");
        String id1 = saved.getString("data");
        check(count("announcement", v1, null) == 1, "draft persisted once");
        check("draft".equals(rowStatus(v1)), "draft DB status");
        JSONObject details = call(admin, "GET", "/announcement/getById?id=" + id1, null); code(details, 200);
        check("P10 test body".equals(details.getJSONObject("data").getString("content")), "draft body readable by admin");
        for (String token : city == null ? new String[]{ordinary} : new String[]{ordinary, city}) {
            expectUnchanged(() -> {
                JSONObject userPage = call(token, "GET", "/announcement/page?pageNum=1&pageSize=100", null); code(userPage, 200);
                for (Object item : userPage.getJSONObject("data").getJSONArray("records")) {
                    check("published".equals(((JSONObject)item).getString("publishStatus")), "user page only published");
                    check(!id1.equals(((JSONObject)item).getString("id")), "user page excludes draft");
                }
                code(call(token, "GET", "/announcement/getById?id=" + id1, null), 500);
            });
        }
        JSONObject page = call(admin, "GET", "/announcement/page?pageNum=1&pageSize=100", null); code(page, 200);
        for (Object item : page.getJSONObject("data").getJSONArray("records")) {
            check(((JSONObject)item).get("content") == null, "page omits body");
        }
        JSONObject preview = call(null, "GET", "/announcement/publicPreview", null); code(preview, 200);
        check(preview.getJSONObject("data") == null || !v1.equals(preview.getJSONObject("data").getString("version")), "draft excluded from preview");
        draft.put("id", id1); draft.put("summary", "P10 edited draft");
        code(call(admin, "POST", "/announcement/save", draft), 200);
        code(call(admin, "POST", "/announcement/publish", obj("id", id1)), 200);
        check("published".equals(rowStatus(v1)), "publication persisted");
        expectUnchanged(() -> code(call(admin, "POST", "/announcement/publish", obj("id", id1)), 200));
        preview = call(null, "GET", "/announcement/publicPreview", null); code(preview, 200);
        check(v1.equals(preview.getJSONObject("data").getString("version")), "published preview returned");
        check(preview.getJSONObject("data").keySet().equals(new HashSet<>(Arrays.asList("version","summary","releaseDate","previewStartTime"))), "public fields only");
        expectUnchanged(() -> code(call(admin, "POST", "/announcement/save", draft), 500));
        expectUnchanged(() -> code(call(admin, "POST", "/announcement/save", draft(v1, "2026-10-13")), 500));
        expectUnchanged(() -> code(call(admin, "POST", "/announcement/save", obj("version", "")), 500));
        for (String field : new String[]{"version", "summary", "content", "releaseDate", "previewStartTime", "publicPreviewEnabled"}) {
            JSONObject invalid = draft(prefix + "-invalid", "2026-10-13");
            if (field.equals("version") || field.equals("summary") || field.equals("content")) {
                int length = field.equals("version") ? 51 : field.equals("summary") ? 501 : 20001;
                char[] chars = new char[length]; Arrays.fill(chars, 'x'); invalid.put(field, new String(chars));
            } else invalid.remove(field);
            expectUnchanged(() -> code(call(admin, "POST", "/announcement/save", invalid), 500));
        }
        expectUnchanged(() -> code(call(admin, "GET", "/announcement/page?pageNum=0&pageSize=101", null), 500));
        String secondUser = city == null ? admin : city;
        Long ordinaryId = identity(ordinary), secondId = identity(secondUser);
        for (String token : city == null ? new String[]{ordinary} : new String[]{ordinary, city}) {
            expectUnchanged(() -> {
                code(call(token, "POST", "/announcement/save", draft(prefix + "-unauthorized", "2026-10-13")), 500);
                code(call(token, "POST", "/announcement/publish", obj("id", id1)), 500);
                code(call(token, "POST", "/announcement/setCarousel", obj("enabled", true)), 500);
                code(call(token, "GET", "/announcement/page?pageNum=1&pageSize=10", null), 200);
                JSONObject published = call(token, "GET", "/announcement/getById?id=" + id1, null); code(published, 200);
                check(v1.equals(published.getJSONObject("data").getString("version")), "user reads published detail");
            });
        }
        check(!current(ordinary).getBooleanValue("confirmed"), "ordinary initially unconfirmed");
        check(!current(secondUser).getBooleanValue("confirmed"), "second user independently unconfirmed");
        JSONObject confirm = obj("version", v1); confirm.put("userId", secondId);
        code(call(ordinary, "POST", "/announcement/confirm", confirm), 200);
        code(call(ordinary, "POST", "/announcement/confirm", confirm), 200);
        check(count("announcement_confirmation", v1, ordinaryId) == 1, "duplicate confirm single DB row");
        check(count("announcement_confirmation", v1, secondId) == 0, "forged userId ignored");
        check(current(ordinary).getBooleanValue("confirmed"), "ordinary confirmed");
        check(!current(secondUser).getBooleanValue("confirmed"), "other user remains unconfirmed");
        expectUnchanged(() -> code(call(ordinary, "POST", "/announcement/confirm", obj("version", prefix + "-unknown")), 500));
        code(call(admin, "POST", "/announcement/setCarousel", obj("enabled", true)), 200);
        check(carousel() && current(ordinary).getBooleanValue("carouselEnabled"), "global switch enabled");
        code(call(admin, "POST", "/announcement/setCarousel", obj("enabled", false)), 200);
        check(!carousel() && !current(secondUser).getBooleanValue("carouselEnabled"), "global switch disabled");
        JSONObject next = draft(v2, "2026-10-14");
        next.put("previewStartTime", "2099-01-01 00:00:00");
        JSONObject nextSaved = call(admin, "POST", "/announcement/save", next); code(nextSaved, 200);
        expectUnchanged(() -> code(call(secondUser, "POST", "/announcement/confirm", obj("version", v2)), 500));
        code(call(admin, "POST", "/announcement/publish", obj("id", nextSaved.getString("data"))), 200);
        check(v2.equals(current(ordinary).getString("version")) && !current(ordinary).getBooleanValue("confirmed"), "new version unconfirmed");
        check(v2.equals(current(secondUser).getString("version")) && !current(secondUser).getBooleanValue("confirmed"), "new version isolation");
        preview = call(null, "GET", "/announcement/publicPreview", null); code(preview, 200);
        check(v1.equals(preview.getJSONObject("data").getString("version")), "future preview excluded");
        check(!carousel(), "publish preserves global switch");
        ExecutorService workers = Executors.newFixedThreadPool(4);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i=0; i<4; i++) futures.add(workers.submit(() -> {
                try { code(call(secondUser, "POST", "/announcement/confirm", obj("version", v2)), 200); }
                catch (Exception ex) { throw new RuntimeException(ex); }
            }));
            for (Future<?> future : futures) future.get(25, TimeUnit.SECONDS);
        } finally { workers.shutdownNow(); }
        check(count("announcement_confirmation", v2, secondId) == 1, "concurrent confirm single DB row");
        check(count("announcement_confirmation", v1, ordinaryId) == 1, "old confirmation preserved");
        System.out.println("verifiedIds announcement1="+id1+" announcement2="+nextSaved.getString("data")+" ordinary="+ordinaryId+" secondUser="+secondId);
    }

    private static String login(String role) throws Exception {
        String token = System.getenv("P10_" + role + "_TOKEN");
        if (token != null && !token.isEmpty()) {
            identity(token);
            return token;
        }
        if (System.getenv("P10_"+role+"_USER") == null) return null;
        JSONObject body = obj("username", RSAEncrypt.encrypt(System.getenv("P10_"+role+"_USER"), RSAEncrypt.FONT_PUBLIC_KEY));
        body.put("password", RSAEncrypt.encrypt(System.getenv("P10_"+role+"_PASSWORD"), RSAEncrypt.FONT_PUBLIC_KEY));
        body.put("key", System.getenv("P10_"+role+"_CAPTCHA_KEY")); body.put("captcha", System.getenv("P10_"+role+"_CAPTCHA"));
        JSONObject result = call(null,"POST","/login/loginCaptcha",body);
        if (result.getIntValue("code")!=200) return null;
        System.out.println("authenticated role="+role);
        return result.getString("data");
    }

    private static Long identity(String token) throws Exception {
        JSONObject result = call(token,"GET","/login/getInfo",null); code(result,200);
        Long id = result.getJSONObject("data").getLong("id"); check(id!=null,"authenticated ID available"); return id;
    }
    private static JSONObject current(String token) throws Exception {
        JSONObject result=call(token,"GET","/announcement/current",null); code(result,200); return result.getJSONObject("data");
    }
    private static JSONObject draft(String version,String date) {
        JSONObject body=obj("version",version); body.put("releaseDate",date); body.put("summary","P10 test summary");
        body.put("content","P10 test body"); body.put("publicPreviewEnabled",true); body.put("previewStartTime","2026-10-13 00:00:00"); return body;
    }
    private static JSONObject obj(String key,Object value) { JSONObject body=new JSONObject(); body.put(key,value); return body; }
    private static void code(JSONObject result,int expected) { check(result.getIntValue("code")==expected,"business code="+expected+", actual="+result.get("code")); }
    private static void check(boolean value,String message) { if(!value) throw new IllegalStateException(message); System.out.println("PASS "+message); }
    private interface CheckedAction { void run() throws Exception; }
    private static void expectUnchanged(CheckedAction action) throws Exception { String before=snapshot(); action.run(); check(before.equals(snapshot()),"failed/idempotent operation leaves DB unchanged"); }
    private static String snapshot() throws Exception {
        StringBuilder snapshot=new StringBuilder();
        for(String table:new String[]{"announcement","announcement_confirmation"}) {
            String columns=table.equals("announcement")?"id,version,release_date,summary,content,publish_status,public_preview_enabled,preview_start_time,create_user,create_time,update_user,update_time":"id,user_id,version,confirm_time";
            try(PreparedStatement query=database.prepareStatement("SELECT "+columns+" FROM "+table+" WHERE version LIKE ? ORDER BY id")) {
                query.setString(1,prefix+"%"); try(ResultSet rows=query.executeQuery()) { while(rows.next()) for(int i=1;i<=rows.getMetaData().getColumnCount();i++) snapshot.append(rows.getObject(i)).append('|'); }
            }
        }
        try(PreparedStatement query=database.prepareStatement("SELECT id,enabled,update_user,update_time FROM announcement_carousel_setting WHERE id=1");ResultSet rows=query.executeQuery()) {
            while(rows.next()) for(int i=1;i<=4;i++) snapshot.append(rows.getObject(i)).append('|');
        }
        return snapshot.toString();
    }
    private static long count(String table,String version,Long userId) throws Exception {
        try(PreparedStatement query=database.prepareStatement("SELECT COUNT(1) FROM "+table+" WHERE version=?"+(userId==null?"":" AND user_id=?"))) {
            query.setString(1,version); if(userId!=null) query.setLong(2,userId); try(ResultSet rows=query.executeQuery()){rows.next();return rows.getLong(1);}
        }
    }
    private static String rowStatus(String version) throws Exception { try(PreparedStatement query=database.prepareStatement("SELECT publish_status FROM announcement WHERE version=?")){query.setString(1,version);try(ResultSet rows=query.executeQuery()){rows.next();return rows.getString(1);}} }
    private static boolean carousel() throws Exception { try(PreparedStatement query=database.prepareStatement("SELECT enabled FROM announcement_carousel_setting WHERE id=1");ResultSet rows=query.executeQuery()){check(rows.next(),"global switch exists");return rows.getBoolean(1);} }
    private static JSONObject call(String token,String method,String path,JSONObject body) throws Exception {
        HttpURLConnection connection=(HttpURLConnection)new URL(BASE+path).openConnection();
        connection.setConnectTimeout(5000); connection.setReadTimeout(20000); connection.setRequestMethod(method);
        if(token!=null) connection.setRequestProperty("authToken",token);
        if(body!=null){connection.setRequestProperty("Content-Type","application/json");connection.setDoOutput(true);try(OutputStream out=connection.getOutputStream()){out.write(body.toJSONString().getBytes(StandardCharsets.UTF_8));}}
        int http=connection.getResponseCode(); InputStream stream=http>=400?connection.getErrorStream():connection.getInputStream();
        ByteArrayOutputStream output=new ByteArrayOutputStream(); if(stream!=null)try(InputStream in=stream){byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1)output.write(buffer,0,n);} connection.disconnect();
        JSONObject result=JSON.parseObject(new String(output.toByteArray(),StandardCharsets.UTF_8));
        System.out.println(method+" "+path+" HTTP="+http+" code="+result.get("code")+" message="+result.getString("message")); return result;
    }
}
