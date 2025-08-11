import java.util.concurrent.TimeUnit;

public class AuthService {
    private String currentToken;
    private long tokenExpiryTime;

    // Для тестов используем фиктивные данные
    private static final String MOCK_TOKEN = "mock_token_";
    private static final long TOKEN_LIFETIME = TimeUnit.HOURS.toMillis(1);

    public AuthService(String clientId, String clientSecret) {
        refreshToken();
    }

    public synchronized String getValidToken() {
        if (currentToken == null || System.currentTimeMillis() > tokenExpiryTime) {
            refreshToken();
        }
        return currentToken;
    }

    private void refreshToken() {
        // Генерируем "уникальный" токен для тестов
        this.currentToken = MOCK_TOKEN + System.currentTimeMillis();
        this.tokenExpiryTime = System.currentTimeMillis() + TOKEN_LIFETIME;
    }
}