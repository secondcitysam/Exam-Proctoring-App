// src/main/java/com/ExamSeure102/student/face/PythonMultiFaceDetector.java
package com.ExamSeure102.student.face;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

@Component
public class PythonMultiFaceDetector implements MultiFaceDetector {

    private final RestTemplate rest;
    private final String mlBaseUrl;

    public PythonMultiFaceDetector(RestTemplate mlRestTemplate,
                                   @Value("${ml.base-url:http://localhost:8000}") String mlBaseUrl) {
        this.rest = mlRestTemplate;
        this.mlBaseUrl = mlBaseUrl;
    }

    @Override
    public int countFaces(MultipartFile frame) {
        try {
            byte[] bytes = frame.getBytes();
            String filename = frame.getOriginalFilename() != null ? frame.getOriginalFilename() : "frame.jpg";
            ByteArrayResource res = new ByteArrayResource(bytes) {
                @Override public String getFilename() { return filename; }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("frame", res);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            HttpEntity<MultiValueMap<String, Object>> req = new HttpEntity<>(body, headers);

            var resp = rest.postForEntity(mlBaseUrl + "/detect/faces", req, FaceCountResponse.class);
            return resp.getBody() == null ? 0 : Math.max(0, resp.getBody().count);
        } catch (Exception e) {
            return 0;
        }
    }

    public static class FaceCountResponse {
        public int count;
    }
}
