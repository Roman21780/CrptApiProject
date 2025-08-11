import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.net.ssl.SSLSession;

public class CrptApi {
    private final ObjectMapper objectMapper;
    private final TimeUnit timeUnit;
    private final int requestLimit;
    private final Deque<Instant> requestTimestamps;
    private final ReentrantLock lock;
    private final AuthService authService;

    public CrptApi(TimeUnit timeUnit, int requestLimit, AuthService authService) {
        this.timeUnit = Objects.requireNonNull(timeUnit);
        this.requestLimit = validateRequestLimit(requestLimit);
        this.authService = Objects.requireNonNull(authService);
        this.requestTimestamps = new ArrayDeque<>(requestLimit);
        this.lock = new ReentrantLock();
        this.objectMapper = createObjectMapper();
    }

    private int validateRequestLimit(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Request limit must be positive");
        }
        return limit;
    }

    private HttpClient createHttpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    private ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        return mapper;
    }

    public void createDocument(Document document, String signature) {
        validateDocument(document);
        validateSignature(signature);

        try {
            waitForRequestLimit();
            String token = authService.getValidToken();
            HttpRequest request = buildRequest(document, signature, token);
            HttpResponse<String> response = executeRequest(request);
            validateResponse(response);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("Operation interrupted", e);
        } catch (Exception e) {
            throw new ApiException("API request failed", e);
        }
    }

    private void validateDocument(Document document) {
        if (document == null) {
            throw new IllegalArgumentException("Document cannot be null");
        }
        if (document.doc_id == null || document.doc_id.isEmpty()) {
            throw new IllegalArgumentException("Document ID is required");
        }
    }

    private void validateSignature(String signature) {
        if (signature == null || signature.trim().isEmpty()) {
            throw new IllegalArgumentException("Signature cannot be empty");
        }
    }

    private void waitForRequestLimit() throws InterruptedException {
        lock.lock();
        try {
            Instant now = Instant.now();
            Instant threshold = now.minusMillis(timeUnit.toMillis(1));

            while (!requestTimestamps.isEmpty() && requestTimestamps.peekFirst().isBefore(threshold)) {
                requestTimestamps.pollFirst();
            }

            if (requestTimestamps.size() >= requestLimit) {
                long waitTime = Duration.between(threshold, requestTimestamps.peekFirst()).toMillis();
                if (waitTime > 0) {
                    Thread.sleep(waitTime);
                    now = Instant.now();
                    threshold = now.minusMillis(timeUnit.toMillis(1));
                    Instant finalThreshold = threshold;
                    requestTimestamps.removeIf(ts -> ts.isBefore(finalThreshold));
                }
            }

            requestTimestamps.addLast(now);
        } finally {
            lock.unlock();
        }
    }

    private HttpRequest buildRequest(Document document, String signature, String token) throws JsonProcessingException {
        String requestBody = objectMapper.writeValueAsString(new DocumentRequest(document, signature));

        String apiUrl = "https://ismp.crpt.ru/api/v3/lk/documents/create";
        return HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
    }

    private HttpResponse<String> executeRequest(HttpRequest request) throws IOException, InterruptedException {
        // В тестовом режиме не выполняем реальные HTTP-запросы
        System.out.println("Тестовый режим: реальный запрос не отправлен");
        System.out.println("URL: " + request.uri());
        System.out.println("Headers: " + request.headers());

        return new HttpResponse<>() {
            @Override
            public int statusCode() {
                return 200; // Имитируем успешный ответ
            }

            @Override
            public HttpRequest request() {
                return request;
            }

            @Override
            public Optional<HttpResponse<String>> previousResponse() {
                return Optional.empty();
            }

            @Override
            public HttpHeaders headers() {
                return null;
            }

            @Override
            public String body() {
                return "{\"status\":\"success\", \"message\":\"Test mode - no real request was made\"}";
            }

            @Override
            public Optional<SSLSession> sslSession() {
                return Optional.empty();
            }

            @Override
            public URI uri() {
                return null;
            }

            @Override
            public HttpClient.Version version() {
                return null;
            }
        };
    }

    private void validateResponse(HttpResponse<String> response) {
        if (response.statusCode() >= 400) {
            String errorDetails = "Status: " + response.statusCode();
            if (response.body() != null) {
                errorDetails += "\nBody: " + response.body().substring(0, Math.min(200, response.body().length()));
            }
            throw new ApiException("API error: " + errorDetails);
        }
    }

    private static class DocumentRequest {
        public final Document document;
        public final String signature;

        public DocumentRequest(Document document, String signature) {
            this.document = document;
            this.signature = signature;
        }
    }

    public static class Document {
        public Description description;
        public String doc_id;
        public String doc_status;
        public String doc_type;
        public boolean importRequest;
        public String owner_inn;
        public String participant_inn;
        public String producer_inn;
        public String production_date;
        public String production_type;
        public Product[] products;
        public String reg_date;
        public String reg_number;
    }

    public static class Description {
        public String participantInn;
    }

    public static class Product {
        public String certificate_document;
        public String certificate_document_date;
        public String certificate_document_number;
        public String owner_inn;
        public String producer_inn;
        public String production_date;
        public String tnved_code;
        public String uit_code;
        public String uitu_code;
    }

    public static class ApiException extends RuntimeException {
        public ApiException(String message) {
            super(message);
        }

        public ApiException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}