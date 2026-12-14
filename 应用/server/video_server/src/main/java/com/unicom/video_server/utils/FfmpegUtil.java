package com.unicom.video_server.utils;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云（商企版）v1.0]
 * @date 2024/9/13
 */

@Component
@Slf4j
@Getter
public class FfmpegUtil {

    @Value("${ffmpeg.path}")
    private String ffmpegPath;

    @Value("${ffmpeg.snapFilePath}")
    private String snapFilePath;

    @Value("${ffmpeg.area}")
    private String area;

    @Value("${ffmpeg.internal}")
    private String internal;


    public void cloudMp4Snap(String url, String time, String outputFile) {
        // 首先处理云存链接
        if (url.contains(area) && !url.contains(internal)) {
            url = url.replace(area, internal);
        }

        try {
            //构建FFmpeg命令行
            String[] command = {
                    ffmpegPath,
                    "-ss", time,
                    "-i", url,
                    "-vframes", "1",
                    "-q:v", "30", outputFile
            };

            StringBuilder cmd = new StringBuilder();
            for (String s : command) {
                cmd.append(s).append(" ");
            }
            log.info("截图命令为：{}", cmd);

            Process process = new ProcessBuilder(command).start();

            // 捕获标准输出和错误输出
//            Thread stdoutThread = new Thread(() -> {
//                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
//                String line;
//                try {
//                    while ((line = reader.readLine()) != null) {
//                        log.info(line);
//                    }
//                } catch (IOException e) {
//                    log.error("读取FFmpeg输出时发生错误", e);
//                }
//            });
//            stdoutThread.setDaemon(true);
//            stdoutThread.start();
//
//            Thread stderrThread = new Thread(() -> {
//                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
//                String line;
//                try {
//                    while ((line = reader.readLine()) != null) {
//                        log.error(line);
//                    }
//                } catch (IOException e) {
//                    log.error("读取FFmpeg错误输出时发生错误", e);
//                }
//            });
//            stderrThread.setDaemon(true);
//            stderrThread.start();
//
//            // 等待FFmpeg进程结束
            int exitCode = process.waitFor();
//            stdoutThread.join();
//            stderrThread.join();


            if (exitCode == 0) {
                log.info("录像截图成功！");
            } else {
                log.error("录像截图失败，错误码：" + exitCode);
            }
        } catch (InterruptedException | IOException e) {
            log.info(e.getMessage());
            Thread.currentThread().interrupt();
        }
    }

}
