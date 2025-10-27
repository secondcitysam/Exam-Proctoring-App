package com.ExamSeure102.student.object;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Component
public class PythonObjectDetector implements ObjectDetector {

    private final RestTemplate rest;
    private final String mlBaseUrl;

    public PythonObjectDetector(RestTemplate mlRestTemplate,
                                @Value("${ml.base-url:http://localhost:8000}") String mlBaseUrl) {
        this.rest = mlRestTemplate;
        this.mlBaseUrl = mlBaseUrl;
    }

    @Override
    public List<Detection> detect(MultipartFile frame) {
        try {
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

            byte[] bytes = frame.getBytes();
            String filename = frame.getOriginalFilename() != null ? frame.getOriginalFilename() : "frame.jpg";

            ByteArrayResource frameResource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() { return filename; }
            };

            body.add("frame", frameResource);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            HttpEntity<MultiValueMap<String, Object>> req = new HttpEntity<>(body, headers);

            ResponseEntity<PythonDetections> resp = rest.postForEntity(
                    mlBaseUrl + "/detect/objects", req, PythonDetections.class
            );

            PythonDetections dets = resp.getBody();
            if (dets == null || dets.detections == null) return List.of();

            List<Detection> out = new ArrayList<>();
            for (var d : dets.detections) {
                out.add(new Detection(d.name, d.confidence, d.x1, d.y1, d.x2, d.y2));
            }
            return out;

        } catch (Exception e) {
            return List.of();
        }
    }

    // Map FastAPI response
    public static class PythonDetections {
        public List<PythonDetection> detections;
    }
    public static class PythonDetection {
        public String name;
        public double confidence;
        public int x1;
        public int y1;
        public int x2;
        public int y2;
    }
}
