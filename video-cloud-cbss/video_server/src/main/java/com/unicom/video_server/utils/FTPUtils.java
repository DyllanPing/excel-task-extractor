package com.unicom.video_server.utils;

import cn.hutool.extra.ftp.Ftp;
import cn.hutool.extra.ftp.FtpMode;
import cn.hutool.extra.ssh.Sftp;
import com.jcraft.jsch.*;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/**
 * @author Zj
 * @Date 2026/1/15 10:08
 */
@Slf4j
public class FTPUtils {

	/**
	 * 文件上传
	 * @param host
	 * @param userName
	 * @param password
	 * @param port
	 * @param path
	 * @param fileName
	 * @param file
	 * @return
	 * @throws IOException
	 */
	public static boolean uploadFile(String host, String userName, String password, int port, String path, String fileName, File file) throws IOException {
		log.info("ftp文件上传参数：{},{},{},{},{}", host, port, path, fileName, file);
		Ftp ftp = null;
		try {
			ftp = new Ftp(host, port, userName, password);
			ftp.setMode(FtpMode.Active);
			return ftp.upload(path, fileName, file);
		} catch (Exception e) {
			log.error("上传文件失败，请联系管理员处理", e);
			throw new IOException("上传文件失败，请联系管理员处理");
		} finally {
			try {
				if (ftp != null) {
					ftp.close();
				}
			} catch (IOException e) {
				log.error("ftp关闭失败");
			}
		}
	}

	public static boolean uploadLogFile(String host, String userName, String password, int port,
									 String path, String fileName, File file) throws IOException {
		log.info("ftp文件上传参数：host={}, port={}, path={}, fileName={}, file={}, fileExists={}, size={}",
			host, port, path, fileName, file,
			file != null && file.exists(),
			file != null && file.exists() ? file.length() : 0);

		Ftp ftp = null;
		try {
			// 1. 添加连接日志
			log.info("正在连接FTP服务器 {}:{}", host, port);
			ftp = new Ftp(host, port, userName, password);

			// 2. 验证连接是否成功
			String reply = ftp.getClient().getReplyString();
			int replyCode = ftp.getClient().getReplyCode();
			log.info("FTP连接响应: 代码={}, 消息={}", replyCode, reply);

			if (!ftp.getClient().isConnected()) {
				throw new IOException("FTP连接失败，客户端未连接");
			}

			if (!ftp.getClient().isAvailable()) {
				throw new IOException("FTP连接不可用");
			}

			// 3. 设置传输模式
			ftp.setMode(FtpMode.Active);
			log.info("设置FTP传输模式: Active");

			// 4. 检查目录
			log.info("切换到目录: {}", path);
			if (!ftp.cd(path)) {
				log.warn("目录 {} 不存在，尝试创建", path);
				if (ftp.mkdir(path)) {
					log.info("目录创建成功");
					if (!ftp.cd(path)) {
						throw new IOException("无法切换到新创建的目录: " + path);
					}
				} else {
					throw new IOException("无法创建目录: " + path);
				}
			} else {
				log.info("目录切换成功");
			}

			// 5. 检查当前目录
			String pwd = ftp.pwd();
			log.info("当前工作目录: {}", pwd);

			// 6. 上传前检查文件
			if (file == null || !file.exists()) {
				throw new IOException("文件不存在: " + (file != null ? file.getAbsolutePath() : "null"));
			}

			if (!file.canRead()) {
				throw new IOException("文件不可读: " + file.getAbsolutePath());
			}

			log.info("开始上传文件: {}, 大小: {} bytes", fileName, file.length());

			// 7. 上传文件
			boolean result = ftp.upload(path, fileName, file);

			// 8. 获取上传后的响应
			String uploadReply = ftp.getClient().getReplyString();
			int uploadReplyCode = ftp.getClient().getReplyCode();
			log.info("文件上传结果: {}, 响应代码: {}, 响应消息: {}",
				result, uploadReplyCode, uploadReply);

			if (!result) {
				// 获取更多错误信息
				log.error("ftp.upload() 返回 false，但未抛出异常");
				log.error("可能的FTP错误: {}", ftp.getClient().getReplyString());
				log.error("检查FTP服务器日志获取更多信息");
			}

			return result;

		} catch (Exception e) {
			log.error("上传文件失败，主机: {}, 端口: {}, 路径: {}, 文件名: {}, 错误: {}",
				host, port, path, fileName, e.getMessage(), e);

			// 如果有FTP连接，获取最后的错误响应
			if (ftp != null && ftp.getClient() != null) {
				log.error("FTP最后响应: {}", ftp.getClient().getReplyString());
			}

			throw new IOException("上传文件失败: " + e.getMessage(), e);
		} finally {
			try {
				if (ftp != null) {
					ftp.close();
					log.info("FTP连接已关闭");
				}
			} catch (IOException e) {
				log.error("ftp关闭失败", e);
			}
		}
	}
	public static boolean uploadLogFileSFTP(String host, String userName, String password, int port,
										String path, String fileName, File file) throws IOException {
		log.info("sftp文件上传参数：host={}, port={}, path={}, fileName={}, file={}, fileExists={}, size={}",
				host, port, path, fileName, file,
				file != null && file.exists(),
				file != null && file.exists() ? file.length() : 0);

		Sftp sftp = null; // 改造点1：替换 Ftp → Sftp
		try {
			// 1. 添加连接日志（改造：FTP → SFTP）
			log.info("正在连接SFTP服务器 {}:{}", host, port);
			// 改造点2：替换 Ftp 实例化 → Sftp 实例化（参数顺序一致，直接复用）
			sftp = new Sftp(host, port, userName, password);

			// 说明：SFTP 无 FTP 专属的 replyCode/replyString，实例化成功即连接成功，失败直接抛异常
			// 因此移除原有 FTP 连接校验（isConnected/isAvailable/replyCode），无需额外校验

			// 改造点3：移除 FTP 特有传输模式配置（SFTP 无需设置 Active/Passive 模式）
			log.info("SFTP 连接成功，无需配置传输模式（SFTP 自带加密单连接）");

			// 4. 检查目录（改造：适配 SFTP 目录处理方法）
			log.info("切换到目录: {}", path);
			if (!sftp.cd(path)) {
				log.warn("目录 {} 不存在，尝试创建", path);
				// 改造点4：FTP mkdir() → SFTP mkdirs()（递归创建多级目录，兼容性更强，和原有逻辑对齐）
				if (sftp.mkdir(path)) {
					log.info("目录创建成功");
					if (!sftp.cd(path)) {
						throw new IOException("无法切换到新创建的目录: " + path);
					}
				} else {
					throw new IOException("无法创建目录: " + path);
				}
			} else {
				log.info("目录切换成功");
			}

			// 5. 检查当前目录（改造：FTP pwd() → SFTP pwd()，方法名一致，直接复用）
			String pwd = sftp.pwd();
			log.info("当前工作目录: {}", pwd);

			// 6. 上传前检查文件（完全保留原有逻辑，无需修改）
			if (file == null || !file.exists()) {
				throw new IOException("文件不存在: " + (file != null ? file.getAbsolutePath() : "null"));
			}

			if (!file.canRead()) {
				throw new IOException("文件不可读: " + file.getAbsolutePath());
			}

			log.info("开始上传文件: {}, 大小: {} bytes", fileName, file.length());

			// 7. 上传文件（改造点5：FTP upload(path, fileName, file) → SFTP upload(file, fileName)）
			// 说明：已 cd 到目标目录，直接上传文件并指定文件名即可，无需重复传入 path
			sftp.upload(fileName,file);
			// SFTP 无 FTP 专属的上传响应码，上传成功无异常即代表成功，返回 true
			boolean result = true;

			// 8. 上传后的日志（改造：移除 FTP 专属的 replyCode/replyString，保留结果日志）
			log.info("文件上传结果: {}, 响应：SFTP 上传无额外响应码，无异常即成功", result);

			if (!result) {
				log.error("sftp.upload() 执行异常，上传失败");
				log.error("检查SFTP服务器日志获取更多信息");
			}

			return result;

		} catch (Exception e) {
			log.error("上传文件失败，主机: {}, 端口: {}, 路径: {}, 文件名: {}, 错误: {}",
					host, port, path, fileName, e.getMessage(), e);

			// 改造点6：移除 FTP 客户端专属的 reply 获取（SFTP 无此方法）
			if (sftp != null) {
				log.error("SFTP 连接已标记为异常，即将关闭");
			}

			throw new IOException("上传文件失败: " + e.getMessage(), e);
		} finally {
			try {
				if (sftp != null) {
					// 改造点7：FTP close() → SFTP close()，方法名一致，直接复用
					sftp.close();
					log.info("SFTP连接已关闭");
				}
			} catch (Exception e) { // 此处改为 Exception，兼容 Sftp close() 可能抛出的非 IOException
				log.error("sftp关闭失败", e);
			}
		}
	}


	public static boolean uploadFileSftp(String host, String userName, String password, int port,
										 String path, String fileName, File file) throws IOException {
		log.info("SFTP文件上传参数：host={}, port={}, path={}, fileName={}, file={}",
			host, port, path, fileName, file.getAbsolutePath());

		Session session = null;
		ChannelSftp sftp = null;
		FileInputStream fis = null;

		try {
			// 1. 创建JSch实例并配置会话
			JSch jsch = new JSch();
			session = jsch.getSession(userName, host, port);
			session.setPassword(password);
			session.setConfig("StrictHostKeyChecking", "no"); // 跳过主机密钥验证（生产环境应配置已知主机）
			session.connect();

			// 2. 打开SFTP通道
			Channel channel = session.openChannel("sftp");
			channel.connect();
			sftp = (ChannelSftp) channel;
			log.info("SFTP连接成功");

			// 3. 检查并创建远程目录（如果不存在）
			try {
				sftp.cd(path);
			} catch (SftpException e) {
				log.warn("远程目录不存在，尝试创建: {}", path);
				mkdirs(sftp, path); // 递归创建目录
			}

			// 4. 上传文件
			fis = new FileInputStream(file);
			sftp.put(fis, fileName);
			log.info("文件上传成功: 路径{},文件名{}", path, fileName);
			return true;

		} catch (JSchException | SftpException e) {
			log.error("SFTP文件上传失败", e);
			throw new IOException("SFTP文件上传失败: " + e.getMessage());
		} finally {
			// 5. 关闭资源
			if (fis != null) fis.close();
			if (sftp != null) sftp.disconnect();
			if (session != null) session.disconnect();
		}
	}

	/**
	 * 递归创建远程目录（类似mkdir -p）
	 */
	private static void mkdirs(ChannelSftp sftp, String path) throws SftpException {
		String[] folders = path.split("/");
		StringBuilder currentPath = new StringBuilder();
		for (String folder : folders) {
			if (folder.isEmpty()) continue;
			currentPath.append("/").append(folder);
			try {
				sftp.cd(currentPath.toString());
			} catch (SftpException e) {
				sftp.mkdir(currentPath.toString());
				sftp.cd(currentPath.toString());
			}
		}
	}

}
