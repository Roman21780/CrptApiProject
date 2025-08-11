import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) {
        // Тестовые фиктивные учетные данные
        String fakeClientId = "test_client_id";
        String fakeClientSecret = "test_client_secret";

        try {
            // Инициализация с тестовыми данными
            AuthService authService = new AuthService(fakeClientId, fakeClientSecret);
            CrptApi api = new CrptApi(TimeUnit.SECONDS, 5, authService);

            // Создаем тестовый документ
            CrptApi.Document doc = createTestDocument();
            String fakeSignature = "test_signature_" + System.currentTimeMillis();

            System.out.println("Отправка тестового документа...");
            api.createDocument(doc, fakeSignature);
            System.out.println("Тестовый запрос выполнен успешно (в реальности не отправлялся)");

        } catch (Exception e) {
            System.err.println("Тестовая ошибка:");
            e.printStackTrace();
        }
    }

    private static CrptApi.Document createTestDocument() {
        CrptApi.Document doc = new CrptApi.Document();
        doc.doc_id = "test_doc_" + System.currentTimeMillis();
        doc.doc_status = "DRAFT";
        doc.doc_type = "LP_INTRODUCE_GOODS";
        doc.importRequest = true;
        doc.owner_inn = "1234567890";
        doc.participant_inn = "1234567890";
        doc.producer_inn = "1234567890";
        doc.production_date = "2025-01-01";
        doc.production_type = "PRODUCTION";
        doc.reg_date = "2025-01-01";
        doc.reg_number = "TEST_REG_NUMBER";

        CrptApi.Description description = new CrptApi.Description();
        description.participantInn = "1234567890";
        doc.description = description;

        CrptApi.Product product = new CrptApi.Product();
        product.certificate_document = "TEST_CERT";
        product.certificate_document_date = "2025-01-01";
        product.certificate_document_number = "TEST_CERT_NUM";
        product.owner_inn = "1234567890";
        product.producer_inn = "1234567890";
        product.production_date = "2025-01-01";
        product.tnved_code = "TEST_TNVED";
        product.uit_code = "TEST_UIT";
        product.uitu_code = "TEST_UITU";

        doc.products = new CrptApi.Product[]{product};

        return doc;
    }
}