package com.ExamSeure102.student.face;

import com.ExamSeure102.auth.AppUser;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResponseExtractor;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

@Component
public class PythonFaceVerifier implements FaceVerifier {

    private final RestTemplate rest;
    private final String mlBaseUrl;

    public PythonFaceVerifier(
            @Qualifier("mlRestTemplate") RestTemplate mlRestTemplate,
            @Value("${ml.base-url:http://localhost:8000}") String mlBaseUrl
    ) {
        this.rest = mlRestTemplate;
        this.mlBaseUrl = mlBaseUrl;
    }

    @Override
    public Result verify(AppUser user, MultipartFile selfie, String referenceImageUrl) {
        return doVerify(user, selfie, null, referenceImageUrl);
    }

    public Result verifyWithReferenceFile(AppUser user, MultipartFile selfie, MultipartFile referenceFile) {
        return doVerify(user, selfie, referenceFile, null);
    }


    private Result doVerify(AppUser user, MultipartFile selfie, MultipartFile referenceFile, String referenceImageUrl) {
        try {
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

            body.add("selfie", asFilePart(selfie, "selfie"));

            // 1) if caller provided a reference file, send that
            if (referenceFile != null && !referenceFile.isEmpty()) {
                body.add("reference", asFilePart(referenceFile, "reference"));

                // 2) otherwise, if we have a URL, try to download it and send as file
            } else if (referenceImageUrl != null && !referenceImageUrl.isBlank()) {
                try {
                    byte[] refBytes = rest.execute(referenceImageUrl, HttpMethod.GET, null,
                            (ResponseExtractor<byte[]>) (ClientHttpResponse r) -> r.getBody().readAllBytes());
                    if (refBytes != null && refBytes.length > 0) {
                        ByteArrayResource refRes = new ByteArrayResource(refBytes) {
                            @Override public String getFilename() { return "reference.jpg"; }
                        };
                        HttpHeaders ph = new HttpHeaders();
                        ph.setContentType(MediaType.IMAGE_JPEG);
                        ContentDisposition cd = ContentDisposition.formData()
                                .name("reference").filename("reference.jpg").build();
                        ph.setContentDisposition(cd);
                        body.add("reference", new HttpEntity<>(refRes, ph));
                    } else {
                        // fall through — do not include reference_url; ML will accept selfie-only
                    }
                } catch (Exception ignore) {
                    // unreachable/private; do not send reference_url; ML will accept selfie-only
                }
            }

            body.add("user_id", String.valueOf(user.getId()));
            body.add("username", user.getUsername());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            HttpEntity<MultiValueMap<String, Object>> req = new HttpEntity<>(body, headers);

            ResponseEntity<FaceVerifyResponse> resp = rest.postForEntity(
                    mlBaseUrl + "/face/verify", req, FaceVerifyResponse.class);

            FaceVerifyResponse r = resp.getBody();
            if (r == null) return new Result(false, null, "No response from ML service");
            return new Result(r.verified, r.score, r.message);

        } catch (RestClientResponseException rex) {
            String msg = rex.getResponseBodyAsString();
            if (msg == null || msg.isBlank()) msg = rex.getMessage();
            return new Result(false, null, "ML HTTP " + rex.getRawStatusCode() + ": " + msg);
        } catch (Exception e) {
            return new Result(false, null, "ML call failed: " + e.getMessage());
        }
    }

    private HttpEntity<ByteArrayResource> asFilePart(MultipartFile file, String partName) throws Exception {
        String tmp = file.getOriginalFilename();
        if (tmp == null || tmp.isBlank()) tmp = "upload.bin";
        final String fname = tmp;

        String ct = file.getContentType();
        if (ct == null || ct.isBlank()) ct = "application/octet-stream";

        byte[] bytes = file.getBytes();
        ByteArrayResource resource = new ByteArrayResource(bytes) {
            @Override public String getFilename() { return fname; }
        };

        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(ct));
        ContentDisposition cd = ContentDisposition.formData()
                .name(partName)
                .filename(fname)
                .build();
        partHeaders.setContentDisposition(cd);

        return new HttpEntity<>(resource, partHeaders);
    }

    public static class FaceVerifyResponse {
        public boolean verified;
        public Double score;
        public String message;
    }
}
