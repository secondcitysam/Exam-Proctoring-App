package com.ExamSeure102.ml;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.net.URI;
import java.util.Enumeration;

@RestController
@RequestMapping("/ml")
public class MLProxyController {

    private final RestTemplate rest;
    private final String mlBaseUrl;

    public MLProxyController(RestTemplate restTemplate,
                             @Value("${ml.base-url:http://localhost:8000}") String mlBaseUrl) {
        this.rest = restTemplate;
        this.mlBaseUrl = mlBaseUrl;
    }

    private HttpHeaders copyHeaders(HttpServletRequest req) {
        HttpHeaders h = new HttpHeaders();
        Enumeration<String> names = req.getHeaderNames();
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            if (name.equalsIgnoreCase("host") || name.equalsIgnoreCase("content-length")) continue;
            Enumeration<String> values = req.getHeaders(name);
            while (values.hasMoreElements()) h.add(name, values.nextElement());
        }
        return h;
    }

    private String targetUrl(HttpServletRequest req) {
        // Preserve the path exactly: /ml/face/verify_live -> http://localhost:8000/ml/face/verify_live
        return mlBaseUrl + req.getRequestURI();
    }

    @RequestMapping(value="/**", method = {RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<?> pipeWithBody(HttpServletRequest req) throws IOException {
        String uri = targetUrl(req);
        HttpHeaders headers = copyHeaders(req);
        byte[] body = StreamUtils.copyToByteArray(req.getInputStream());

        HttpMethod method = HttpMethod.valueOf(req.getMethod());
        HttpEntity<byte[]> entity = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<byte[]> resp = rest.exchange(URI.create(uri), method, entity, byte[].class);
            return ResponseEntity.status(resp.getStatusCode())
                    .headers(resp.getHeaders())
                    .body(resp.getBody());
        } catch (RestClientResponseException rex) {
            // propagate status and body (may be empty)
            HttpHeaders eh = new HttpHeaders();
            eh.setContentType(MediaType.TEXT_PLAIN);
            return new ResponseEntity<>(rex.getResponseBodyAsByteArray(), eh, HttpStatus.valueOf(rex.getRawStatusCode()));
        }
    }

    @RequestMapping(value="/**", method = {RequestMethod.GET, RequestMethod.DELETE})
    public ResponseEntity<?> pipeNoBody(HttpServletRequest req) {
        String uri = targetUrl(req);
        HttpHeaders headers = copyHeaders(req);
        HttpMethod method = HttpMethod.valueOf(req.getMethod());
        try {
            ResponseEntity<byte[]> resp = rest.exchange(URI.create(uri), method, new HttpEntity<>(headers), byte[].class);
            return ResponseEntity.status(resp.getStatusCode())
                    .headers(resp.getHeaders())
                    .body(resp.getBody());
        } catch (RestClientResponseException rex) {
            HttpHeaders eh = new HttpHeaders();
            eh.setContentType(MediaType.TEXT_PLAIN);
            return new ResponseEntity<>(rex.getResponseBodyAsByteArray(), eh, HttpStatus.valueOf(rex.getRawStatusCode()));
        }
    }
}
