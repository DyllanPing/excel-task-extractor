package com.unicom.utils;

import com.amazonaws.ClientConfiguration;
import com.amazonaws.Protocol;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3Client;
import com.amazonaws.services.s3.S3ClientOptions;
import com.amazonaws.services.s3.model.CannedAccessControlList;
import com.amazonaws.services.s3.model.GeneratePresignedUrlRequest;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.unicom.config.OssConfig;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Date;

@Component
public class OssUtil {

    @Resource
    private OssConfig oss;

    //上传，可能内网上传
    private static AmazonS3 s3Up;

    private static AmazonS3 s3Down;

    @PostConstruct
    public void init() {
        BasicAWSCredentials basicAwsCred = new BasicAWSCredentials(oss.getAccessKey(), oss.getKeySecret()); //请替换成您的AccessKey和SecretKey
        ClientConfiguration clientConfiguration = new ClientConfiguration();
        clientConfiguration.setProtocol(Protocol.HTTPS);
        s3Down = new AmazonS3Client(basicAwsCred, clientConfiguration);
        S3ClientOptions options = S3ClientOptions.builder().setPathStyleAccess(true).setPayloadSigningEnabled(true).disableChunkedEncoding().build();
        s3Down.setS3ClientOptions(options);
        s3Down.setEndpoint(oss.getEndPoint().replace("-internal", ""));
        if (oss.isInternal()) {
            s3Up = new AmazonS3Client(basicAwsCred, clientConfiguration);
            s3Up.setS3ClientOptions(options);
            s3Up.setEndpoint(oss.getEndPoint());
        } else {
            s3Up = s3Down;
        }
    }

    public static void putObject(String fileName, InputStream file, ObjectMetadata metadata, CannedAccessControlList acl, String bucketName) {
        s3Up.putObject(new PutObjectRequest(bucketName, fileName, file, metadata).withCannedAcl(acl));
    }

    public static String getObjectUrl(String fileName, String bucketName) {
        try {
            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucketName, fileName);
            // 设置链接过期时间,3分钟
            request.setExpiration(DateUtil.addMinutes(new Date(), 3));
            // 生成共享链接
            return s3Down.generatePresignedUrl(request).toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static void uploadPicture(String fileName, MultipartFile file, String bucketName) throws IOException {
        // 上传到OSS
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(file.getContentType());
        metadata.setContentLength(file.getSize());
        putObject(fileName, file.getInputStream(), metadata, CannedAccessControlList.PublicRead, bucketName);
    }
}
