package com.unicom.video_server.utils;

import org.springframework.web.multipart.MultipartFile;


import java.io.*;

public class BytesToMultipartFile implements MultipartFile {
    private final byte[] content;
    private final String fileName;

    public BytesToMultipartFile(byte[] content, String fileName) {
        this.content = content;
        this.fileName = fileName;
    }

    @Override
    public String getName() { return "file"; }

    @Override
    public String getOriginalFilename() { return fileName; }

    @Override
    public String getContentType() { return "image/jpeg"; }

    @Override
    public boolean isEmpty() { return content == null || content.length == 0; }

    @Override
    public long getSize() { return content.length; }

    @Override
    public byte[] getBytes() { return content; }

    @Override
    public InputStream getInputStream() {
        return new ByteArrayInputStream(content);
    }


    @Override
    public void transferTo(File dest) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(dest)) {
            fos.write(content);
        }
    }
}


