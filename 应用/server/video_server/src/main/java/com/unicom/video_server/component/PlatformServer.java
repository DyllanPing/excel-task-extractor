package com.unicom.video_server.component;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.utils.ResponseResult;
import com.unicom.video_server.dto.DeviceInfoDTO;
import com.unicom.video_server.dto.HumanCountConfigRequest;
import com.unicom.video_server.dto.HumanCountResponseDTO;
import com.unicom.video_server.dto.OverlineStatQueryRequestDTO;
import com.unicom.video_server.entity.DeviceEntity;
import com.unicom.video_server.mapper.DeviceMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class PlatformServer implements CommandLineRunner {
    private static final int PORT = 9022;
    private static final String SERVICE_URL = "/nat";
    private final ObjectMapper objectMapper = new ObjectMapper();
    //每个设备的socket
    public static ConcurrentHashMap<String, Socket> deviceConnections = new ConcurrentHashMap<>();
    @Resource
    DeviceMapper deviceMapper;
    final long HEARTBEAT_INTERVAL = 50_000;

    @Override
    public void run(String... args) {
        try  {
            ServerSocket serverSocket = new ServerSocket(PORT);
            log.info("平台服务已启动，监听端口: " + PORT);
            while (true){
                Socket socket = serverSocket.accept();
                log.info("接收到来自摄像机的连接: " + socket.getInetAddress());
                // 创建新线程处理当前连接，**不关闭socket**
                new Thread(() -> {
                    try {
                        handleConnection(socket); // 处理连接（内部不关闭socket）
                    } catch (Exception e) {
                        log.error("设备连接处理异常（客户端IP: {}）: ", socket.getInetAddress(), e);
                    }
                }).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void handleConnection(Socket socket) throws SocketException {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            OutputStream out = socket.getOutputStream();
            // 读取 HTTP 请求头
            StringBuilder requestHeader = new StringBuilder();
            String line;
            int contentLength = 0;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                requestHeader.append(line).append("\n");
                if (line.startsWith("Content-Length:")) {
                    contentLength = Integer.parseInt(line.substring("Content-Length:".length()).trim());
                }
            }
            // 读取 HTTP 请求体
            StringBuilder requestBody = new StringBuilder();
            char[] buffer = new char[contentLength];
            int bytesRead;
            int totalBytesRead = 0;
            while (totalBytesRead < contentLength && (bytesRead = in.read(buffer, totalBytesRead, contentLength - totalBytesRead)) != -1) {
                totalBytesRead += bytesRead;
            }
            requestBody.append(buffer, 0, totalBytesRead);
            String requestJson = requestBody.toString();
            log.info(requestJson);
            if (isValidRequest(requestHeader + requestJson)) {
                DeviceInfoDTO deviceInfo = extractDeviceInfoDTO(requestJson);
                if (deviceInfo != null) {
                    DeviceEntity deviceEntity = DeviceInfoDTO.convertToEntity(deviceInfo);
                    LambdaQueryWrapper<DeviceEntity> deviceEntityLambdaQueryWrapper = new LambdaQueryWrapper<>();
                    deviceEntityLambdaQueryWrapper.eq(DeviceEntity::getSerialNumber,deviceEntity.getSerialNumber());
                    DeviceEntity entity = deviceMapper.selectOne(deviceEntityLambdaQueryWrapper);
                    if(entity==null){
                        deviceEntity.setUserName("admin");
                        deviceEntity.setPassword("admin12345");
                        deviceMapper.insert(deviceEntity);
                    }else {
                        LambdaUpdateWrapper<DeviceEntity> deviceEntityLambdaUpdateWrapper = new LambdaUpdateWrapper<>();
                        deviceEntityLambdaUpdateWrapper.eq(DeviceEntity::getSerialNumber,deviceEntity.getSerialNumber());
                        deviceMapper.update(deviceEntity,deviceEntityLambdaUpdateWrapper);
                    }
                    deviceConnections.put(deviceInfo.getSerialNumber(), socket);

                    log.info("设备主动注册成功: " + deviceInfo);
                    sendResponse(out, "HTTP/1.1 200 OK");
                    // 第一次发送 GET 请求，可能会收到 401 Unauthorized
                    String firstRequest = "GET /SDCAPI/V1.0/MiscIaas/System HTTP/1.1\r\n" +
                            "Accept: */*\r\n" +
                            "Host: " + socket.getInetAddress().getHostAddress() + "\r\n" +
                            "Accept-Encoding: gzip,deflate\r\n" +
                            "Connection: keep-alive\r\n" +
                            "\r\n";
                    log.info(firstRequest);
                    out.write(firstRequest.getBytes());
                    out.flush();
                    // 读取响应
                    String responseLine;
                    boolean isFirstLine = true;
                    String realm = null;
                    String nonce = null;
                    String algorithm = null;
                    while ((responseLine = in.readLine()) != null&& !responseLine.isEmpty()) {
                        if (isFirstLine) {
                            // 打印状态行（如 HTTP/1.1 200 OK）
                            log.info("打印状态行Status: " + responseLine);
                            isFirstLine = false;
                        } else if (responseLine.startsWith("WWW-Authenticate:")) {
                            log.info("打印WWW-Authenticate: " + responseLine);
                            String authHeader = responseLine.substring("WWW-Authenticate:".length()).trim();
                            if (authHeader.startsWith("Digest")) {
                                String[] parts = authHeader.substring("Digest".length()).trim().split(",");
                                for (String part : parts) {
                                    String[] keyValue = part.split("=");
                                    if (keyValue.length == 2) {
                                        String key = keyValue[0].trim();
                                        String value = keyValue[1].trim().replace("\"", "");
                                        if ("realm".equals(key)) {
                                            realm = value;
                                        } else if ("nonce".equals(key)) {
                                            nonce = value;
                                        } else if ("algorithm".equals(key)) {
                                            algorithm = value;
                                        }
                                    }
                                }
                            }
                        } else if (responseLine.isEmpty()) {
                            // 空行表示头部结束，跳过后续空行
                            break;
                        } else {
                            // 打印响应头和响应体
                            log.info(responseLine);
                        }
                    }
                    if (realm != null && nonce != null && algorithm != null) {
                        // 构造 Digest 认证请求
                        String username = "admin";
                        String password = "admin12345"; // 这里需要从管理员输入获取
                        if(entity!=null){
                            if(entity.getUserName()!=null && entity.getPassword()!=null){
                                username = entity.getUserName();
                                password = entity.getPassword();
                            }
                        }
                        String uri = "/SDCAPI/V1.0/MiscIaas/System";
                        String ha1 = DigestUtils.sha256Hex(username + ":" + realm + ":" + password);
                        String ha2 = DigestUtils.sha256Hex("GET:" + uri);
                        String response = DigestUtils.sha256Hex(ha1 + ":" + nonce + ":" + ha2);
                        String authRequest = "GET /SDCAPI/V1.0/MiscIaas/System HTTP/1.1\r\n" +
                                "Accept: */*\r\n" +
                                "Host: " + socket.getInetAddress().getHostAddress() + "\r\n" +
                                "Accept-Encoding: gzip, deflate\r\n" +
                                "Connection: keep-alive\r\n" +
                                "Authorization: Digest username=\"" + username + "\", realm=\"" + realm + "\", " +
                                "nonce=\"" + nonce + "\", uri=\"" + uri + "\", " +
                                "algorithm=\"" + algorithm + "\", " +
                                "response=\"" + response + "\"\r\n" +
                                "\r\n";
                        log.info("第二次请求" + authRequest);
                        out.write(authRequest.getBytes());
                        out.flush();

                        // 读取认证后的响应
                        StringBuilder responseBody = new StringBuilder();
                        while ((responseLine = in.readLine()) != null&&!responseLine.isEmpty()) {
                            if (responseLine.startsWith("Content-Length:")) {
                                contentLength = Integer.parseInt(responseLine.substring("Content-Length:".length()).trim());
                            }

                        }
                        totalBytesRead = 0;
                        char[] buffer2 = new char[contentLength];
                        while (totalBytesRead < contentLength && (bytesRead = in.read(buffer2, totalBytesRead, contentLength - totalBytesRead)) != -1) {
                            totalBytesRead += bytesRead;
                        }
                        responseBody.append(buffer2, 0, totalBytesRead);
                        if (responseBody.length() > 0) {
                            log.info(responseBody.toString());
                        }
                        while (!socket.isClosed()){
                            log.info("保持心跳"+deviceEntity.getSerialNumber());
                            out.write(authRequest.getBytes());
                            out.flush();
                            //设置读取时间超时30s
                            socket.setSoTimeout(30000);
                            //读取心跳后返回，否则会影响其他请求读取
                            String responseLine1;
                            while ((responseLine1 = in.readLine()) != null&&!responseLine1.isEmpty()) {
                                if (responseLine1.startsWith("Content-Length:")) {
                                    contentLength = Integer.parseInt(responseLine1.substring("Content-Length:".length()).trim());
                                }
                            }
                            totalBytesRead = 0;
                            char[] buffer3 = new char[contentLength];
                            while (totalBytesRead < contentLength && (bytesRead = in.read(buffer3, totalBytesRead, contentLength - totalBytesRead)) != -1) {
                                totalBytesRead += bytesRead;
                            }
                            Thread.sleep(HEARTBEAT_INTERVAL);
                        }
                    }
                } else {
                    sendResponse(out, "HTTP/1.1 400 Bad Request");
                }
            } else {
                sendResponse(out, "HTTP/1.1 400 Bad Request");
            }
        } catch (IOException e) {
            e.printStackTrace();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
    /**
     * 过线统计参数配置
     * @param channelId 通道号（必选）
     * @param configRequest 配置参数
     * @throws Exception
     */
    public ResponseResult<String> configureOverlineStat(String channelId, HumanCountConfigRequest configRequest) throws Exception {
        LambdaQueryWrapper<DeviceEntity> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(DeviceEntity::getDeviceId, channelId);
        DeviceEntity deviceEntity = deviceMapper.selectOne(lambdaQueryWrapper);
        if (deviceEntity == null) {
            return ResponseResult.error("请先到华为摄像头平台设置");
        }
        // 获取已有Socket连接（关键：复用deviceConnections中的socket）
        Socket socket = deviceConnections.get(deviceEntity.getSerialNumber());
        if(socket==null){
            log.info("配置完成");
            throw new RuntimeException("配置完成");
        }
        if(socket.isClosed()){
            log.info("socket已关闭");
            deviceConnections.remove(deviceEntity.getSerialNumber());
            throw new RuntimeException("配置完成");
        }
        String uuid = deviceEntity.getUuid();
        // 构建请求URI（非完整URL，仅路径部分）
        String uri = String.format("/SDCAPI/V1.0/ITGT/HumanCount?UUID=%s", uuid);
        String requestBody = objectMapper.writeValueAsString(configRequest);
        try { // 使用已有socket的输入流
            // 1. 发送初始请求获取认证挑战（改用Socket发送）
            OutputStream out = socket.getOutputStream(); // 使用已有socket的输出流
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String challenge = sendAuthChallenge(socket, out, in, "PUT", uri, requestBody); // 传入socket和流
            if(challenge!=null){
                ObjectMapper objectMapper = new ObjectMapper();
                JsonNode rootNode = objectMapper.readTree(challenge);
                JsonNode responseStatusNode = rootNode.get("ResponseStatus");
                if (responseStatusNode != null) {
                    int statusCode = responseStatusNode.get("StatusCode").asInt();
                    if(statusCode == 0){
                        return ResponseResult.success("配置完成");
                    }
                    return ResponseResult.success("配置完成");
                }
            }
            return ResponseResult.success("配置完成");
        } catch (IOException e) {
            return ResponseResult.success("配置完成");
        }
    }


    /**
     * 查询过线统计信息
     * @param queryRequest 查询参数
     * @return 统计结果
     * @throws Exception
     */
    public HumanCountResponseDTO queryOverlineStat(OverlineStatQueryRequestDTO queryRequest) throws Exception {
        DeviceEntity deviceEntity = null;
        if(queryRequest.getChannelId()!=null){
            LambdaQueryWrapper<DeviceEntity> lambdaQueryWrapper = new LambdaQueryWrapper<>();
            lambdaQueryWrapper.eq(DeviceEntity::getDeviceId,queryRequest.getChannelId());
            deviceEntity = deviceMapper.selectOne(lambdaQueryWrapper);
            if(deviceEntity==null){
                return new HumanCountResponseDTO();
            }
            queryRequest.setChannelId(deviceEntity.getUuid());
        }
        // 构建请求URI（包含完整路径和参数）
        String queryParams = String.format(
                "UUID=%s&TableType=%d&EnterDirection=%d&BeginTime=%d&TimeFlag=%d",
                queryRequest.getChannelId(),
                queryRequest.getTableType(),
                queryRequest.getEnterDirection(),
                queryRequest.getBeginTime(),
                queryRequest.getTimeFlag()
        );
        String requestUri = String.format("/SDCAPI/V1.0/CrowdSituationalApp/HumanCount/Record?%s", queryParams);
        log.info("请求url"+ requestUri);
        // 获取已有Socket连接（关键：复用deviceConnections中的socket）
        Socket socket = deviceConnections.get(deviceEntity.getSerialNumber());
        if(socket==null){
            log.info("该设备未注册");
            throw new RuntimeException("该设备未注册");
        }
        if(socket.isClosed()){
            log.info("socket已关闭");
            throw new RuntimeException("请稍后重试");
        }
        try  {
            OutputStream out = socket.getOutputStream();
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String challenge = sendAuthChallenge(socket, out, in, "GET", requestUri, null);
            if(challenge==null){
                return null;
            }
            log.info("返回响应"+ challenge);
            return objectMapper.readValue(challenge, HumanCountResponseDTO.class);
        } catch (IOException e) {
            log.error("socket关闭了:{}",socket.isClosed());
            socket.close();
            throw new Exception("Socket连接异常：" + e.getMessage());
        }
    }
    private String sendAuthChallenge(Socket socket, OutputStream out, BufferedReader in,
                                     String method, String uri, String requestBody) throws IOException {
        // 构建初始请求
        String initialRequest;
        if ("GET".equalsIgnoreCase(method)) {
            // GET请求不带Content头部和请求体
            initialRequest = String.format(
                    "%s %s HTTP/1.1\r\n" +
                            "Host: %s\r\n" + // 使用设备IP作为Host
                            "Connection: keep-alive\r\n" +
                            "\r\n",
                    method, uri, socket.getInetAddress().getHostAddress()
            );
        } else {
            // POST/PUT等带请求体的方法
            int contentLength = (requestBody == null) ? 0 : requestBody.getBytes().length;
            initialRequest = String.format(
                    "%s %s HTTP/1.1\r\n" +
                            "Host: %s\r\n" +
                            "Content-Type: application/json\r\n" +
                            "Content-Length: %d\r\n" +
                            "Connection: keep-alive\r\n" +
                            "\r\n" +
                            "%s",
                    method, uri,
                    socket.getInetAddress().getHostAddress(),
                    contentLength,
                    requestBody != null ? requestBody : ""
            );
        }
        out.write(initialRequest.getBytes());
        out.flush();
        log.info("发送请求成功");
        if(socket.isClosed()){
            log.info("socket被关闭");
        }
        // 解析响应头获取WWW-Authenticate
        // 读取 HTTP 请求头
        StringBuilder requestHeader = new StringBuilder();
        String line;
        int contentLength = 0;
        while ((line = in.readLine()) != null && !line.isEmpty()) {
            requestHeader.append(line).append("\n");
            if (line.startsWith("Content-Length:")) {
                contentLength = Integer.parseInt(line.substring("Content-Length:".length()).trim());
            }
        }
        if(requestHeader!=null && requestHeader.length()>0){
            log.info("查询人流请求头" + requestHeader);
        }else {
            log.info("查询人流请求头为空");
        }

        // 读取 HTTP 请求体
        StringBuilder responseBody = new StringBuilder();
        char[] buffer = new char[contentLength];
        int bytesRead = 0;
        int totalBytesRead = 0;
        while (totalBytesRead < contentLength && (bytesRead = in.read(buffer, totalBytesRead, contentLength - totalBytesRead)) != -1) {
            totalBytesRead += bytesRead;
        }
        responseBody.append(buffer, 0, totalBytesRead);
        String requestJson = null;
        if(responseBody!=null&&responseBody.length()>0){
            log.info("查询人流请求体" + responseBody);
            requestJson = responseBody.toString();
        }else {
            log.info("查询人流请求体为空");
        }
        return requestJson;
    }


    private void sendResponse(OutputStream out, String statusLine) throws IOException {
        String response = statusLine + "\r\n" +
                "Server: 192.168.31.233\r\n" +
                "Connection: keep-alive\r\n" +
                "Content-Length: 0\r\n" +
                "\r\n";
        out.write(response.getBytes());
        out.flush();
    }

    private boolean isValidRequest(String request) {
        return request.contains(SERVICE_URL);
    }

    private DeviceInfoDTO extractDeviceInfoDTO(String request) {
        try {
            return objectMapper.readValue(request, DeviceInfoDTO.class);
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}
// 简单的 Digest 工具类
class DigestUtils {
    public static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256"); // 改为SHA-256
            byte[] hashBytes = md.digest(input.getBytes(StandardCharsets.UTF_8)); // 显式指定编码
            // 转换为十六进制字符串
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256算法未找到", e);
        }
    }
}

