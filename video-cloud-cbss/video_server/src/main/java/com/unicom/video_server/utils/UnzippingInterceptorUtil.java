package com.unicom.video_server.utils;

import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import okhttp3.internal.http.RealResponseBody;
import okio.GzipSource;
import okio.Okio;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;

@Slf4j
public class UnzippingInterceptorUtil implements Interceptor {

    public static final String TAG = "LogInterceptor";
    @Value("${feign.okhttp.log-enabled}")
    private boolean logEnabled;

    @Override
    public Response intercept(Interceptor.Chain chain) throws IOException {

        Response response = chain.proceed(chain.request());

        if (logEnabled) {
            Request request = chain.request();
            long startTime = System.currentTimeMillis();
            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;
            assert response.body() != null;
            String content = response.body().string();
            log.info(TAG, "\n");
            log.info(TAG, "----------Start----------------");
            log.info(TAG, "| " + request);
            String method = request.method();
            if ("POST".equals(method)) {
                StringBuilder sb = new StringBuilder();
                if (request.body() instanceof FormBody) {
                    FormBody body = (FormBody) request.body();
                    for (int i = 0; i < body.size(); i++) {
                        sb.append(body.encodedName(i) + "=" + body.encodedValue(i) + ",");
                    }
                    sb.delete(sb.length() - 1, sb.length());
                    log.info(TAG, "| RequestParams:{" + sb + "}");
                }
            }
            log.info(TAG, "| Response:" + content);
            log.info(TAG, "----------End:" + duration + "毫秒----------");
        }
        return unzip(response);
    }


    // copied from okhttp3.internal.http.HttpEngine (because is private)
    private Response unzip(final Response response) {
        if (response.body() == null) {
            return response;
        }

        //check if we have gzip response
        String contentEncoding = response.headers().get("Content-Encoding");

        //this is used to decompress gzipped responses
        if (contentEncoding != null && contentEncoding.equals("gzip")) {
            Long contentLength = response.body().contentLength();
            GzipSource responseBody = new GzipSource(response.body().source());
            Headers strippedHeaders = response.headers().newBuilder().build();
            return response.newBuilder().headers(strippedHeaders)
                    .body(new RealResponseBody(response.body().contentType().toString(), contentLength, Okio.buffer(responseBody)))
                    .build();
        } else {
            return response;
        }
    }
}
