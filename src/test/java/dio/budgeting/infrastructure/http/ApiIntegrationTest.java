package dio.budgeting.infrastructure.http;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integração ponta a ponta (controllers + casos de uso + JPA/H2 + IA SIMULADA), sem chaves de API.
 * O limite de áudio é reduzido para 1 KB para testar o erro 413 sem arquivos grandes.
 */
@Tag("integration")
@SpringBootTest(properties = "bytebank.audio.max-size=1KB")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    private static final LocalDate YESTERDAY = LocalDate.now(ZoneId.of("America/Sao_Paulo")).minusDays(1);
    private static final LocalDate TWO_DAYS_AGO = YESTERDAY.minusDays(1);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanTransactions() {
        jdbc.update("delete from transactions");
    }

    private static byte[] wav() {
        byte[] b = new byte[64];
        System.arraycopy("RIFF".getBytes(StandardCharsets.US_ASCII), 0, b, 0, 4);
        System.arraycopy("WAVE".getBytes(StandardCharsets.US_ASCII), 0, b, 8, 4);
        return b;
    }

    private MvcResult createTransaction(String type, String amount, String category, LocalDate date) throws Exception {
        String body = """
                {"description":"Teste %s","amount":%s,"type":"%s","category":"%s","date":"%s"}
                """.formatted(category, amount, type, category, date);
        return mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8).content(body))
                .andExpect(status().isCreated()).andReturn();
    }

    // ------------------------------------------------------------------ transações

    @Test
    void createsAndFetchesATransaction() throws Exception {
        String body = """
                {"description":"Compras no supermercado","amount":85.50,"type":"DESPESA","category":"alimentação","date":"%s"}
                """.formatted(YESTERDAY);

        MvcResult created = mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/transactions/")))
                .andExpect(jsonPath("$.amount").value(85.5))
                .andExpect(jsonPath("$.type").value("DESPESA"))
                .andExpect(jsonPath("$.category").value("Alimentação"))
                .andExpect(jsonPath("$.date").value(YESTERDAY.toString()))
                .andReturn();

        String location = created.getResponse().getHeader("Location");
        mvc.perform(get(location)).andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Compras no supermercado"));
    }

    @Test
    void rejectsInvalidPayloadsWithStandardErrorFormat() throws Exception {
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"\",\"amount\":-5,\"type\":\"DESPESA\",\"category\":\"Outros\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/v1/transactions"))
                .andExpect(jsonPath("$.details", hasSize(2)));

        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content("{nao-e-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"x\",\"amount\":10.001,\"type\":\"DESPESA\",\"category\":\"Outros\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void appliesCentralizedFinancialValidation() throws Exception {
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"x\",\"amount\":10,\"type\":\"TRANSFERENCIA\",\"category\":\"Outros\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"x\",\"amount\":10,\"type\":\"DESPESA\",\"category\":\"Outros\",\"date\":\""
                                + LocalDate.now().plusDays(30) + "\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details[0]").value("A data não pode estar no futuro."));
    }

    @Test
    void unknownAndMalformedIdsAreHandled() throws Exception {
        mvc.perform(get("/api/v1/transactions/" + java.util.UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TRANSACTION_NOT_FOUND"));
        mvc.perform(get("/api/v1/transactions/abc"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void listsWithFiltersAndPagination() throws Exception {
        createTransaction("DESPESA", "10.00", "Transporte", YESTERDAY);
        createTransaction("DESPESA", "20.00", "Alimentação", YESTERDAY);
        createTransaction("RECEITA", "100.00", "Salário", TWO_DAYS_AGO);

        mvc.perform(get("/api/v1/transactions")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
        mvc.perform(get("/api/v1/transactions").param("type", "despesa").param("size", "1"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items", hasSize(1)));
        mvc.perform(get("/api/v1/transactions").param("category", "alimentacao"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/v1/transactions").param("from", YESTERDAY.toString()).param("to", YESTERDAY.toString()))
                .andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/v1/transactions").param("size", "0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/transactions").param("from", "ontem")).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ resumos

    @Test
    void financeEndpointsComputeFromTheDatabase() throws Exception {
        createTransaction("RECEITA", "1000.00", "Salário", YESTERDAY);
        createTransaction("DESPESA", "250.00", "Alimentação", YESTERDAY);
        createTransaction("DESPESA", "100.00", "Transporte", TWO_DAYS_AGO);

        mvc.perform(get("/api/v1/finance/balance")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(1000.0))
                .andExpect(jsonPath("$.totalExpense").value(350.0))
                .andExpect(jsonPath("$.balance").value(650.0));

        mvc.perform(get("/api/v1/finance/totals").param("type", "DESPESA").param("category", "transporte"))
                .andExpect(jsonPath("$.total").value(100.0))
                .andExpect(jsonPath("$.category").value("Transporte"));

        mvc.perform(get("/api/v1/finance/totals").param("type", "DESPESA"))
                .andExpect(jsonPath("$.total").value(350.0))
                .andExpect(jsonPath("$.byCategory['Alimentação']").value(250.0));

        mvc.perform(get("/api/v1/finance/summary"))
                .andExpect(jsonPath("$.transactionCount").value(3))
                .andExpect(jsonPath("$.balance").value(650.0))
                .andExpect(jsonPath("$.expensesByCategory.Transporte").value(100.0));

        mvc.perform(get("/api/v1/finance/summary").param("period", "TODAY"))
                .andExpect(jsonPath("$.transactionCount").value(0));

        mvc.perform(get("/api/v1/finance/history")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].month").exists())
                .andExpect(jsonPath("$[0].transactionCount").value(greaterThan(0)));

        mvc.perform(get("/api/v1/finance/balance").param("period", "QUINZENA"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/v1/finance/totals")).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ assistente (simulado)

    @Test
    void statusReportsSimulatedMode() throws Exception {
        mvc.perform(get("/api/v1/assistant/status")).andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("SIMULATED"))
                .andExpect(jsonPath("$.simulated").value(true));
    }

    @Test
    void textCommandRegistersTransactionThroughTheUseCases() throws Exception {
        mvc.perform(post("/api/v1/assistant/chat").contentType(MediaType.APPLICATION_JSON)
                        .characterEncoding(StandardCharsets.UTF_8)
                        .content("{\"message\":\"Gastei 50 reais com alimentação.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("SIMULATED"))
                .andExpect(jsonPath("$.simulated").value(true))
                .andExpect(jsonPath("$.reply").value(containsString("MODO SIMULADO")));

        mvc.perform(get("/api/v1/transactions").param("category", "alimentacao"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].amount").value(50.0))
                .andExpect(jsonPath("$.items[0].type").value("DESPESA"));
    }

    @Test
    void rejectsBlankAndOversizedMessages() throws Exception {
        mvc.perform(post("/api/v1/assistant/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"  \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/assistant/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"" + "a".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void textCommandCanReturnSpeechAudio() throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/assistant/chat/speech").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Qual é meu saldo atual?\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-AI-Mode", "SIMULATED"))
                .andExpect(header().exists("X-Reply-Text"))
                .andExpect(content().contentType("audio/wav"))
                .andReturn();
        assertThat(result.getResponse().getContentAsByteArray().length).isGreaterThan(44);
    }

    // ------------------------------------------------------------------ áudio

    @Test
    void voiceCommandRunsTheFullFlowInSimulatedMode() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "voz.wav", "audio/wav", wav());

        mvc.perform(multipart("/api/v1/assistant/audio").file(file)
                        .param("simulatedTranscript", "Recebi 300 reais de freelance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transcript").value("Recebi 300 reais de freelance"))
                .andExpect(jsonPath("$.simulated").value(true));

        mvc.perform(get("/api/v1/finance/balance")).andExpect(jsonPath("$.balance").value(300.0));
    }

    @Test
    void voiceCommandCanReturnSpeechWithHeaders() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "voz.wav", "audio/wav", wav());

        mvc.perform(multipart("/api/v1/assistant/audio/speech").file(file)
                        .param("simulatedTranscript", "Qual é meu saldo atual?"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-AI-Mode", "SIMULATED"))
                .andExpect(header().exists("X-Transcript"))
                .andExpect(content().contentType("audio/wav"));
    }

    @Test
    void simulatedTranscriptionNeverInventsTheText() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "voz.wav", "audio/wav", wav());

        mvc.perform(multipart("/api/v1/assistant/audio").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("simulatedTranscript")));
    }

    @Test
    void validatesAudioFiles() throws Exception {
        mvc.perform(multipart("/api/v1/assistant/audio")
                        .file(new MockMultipartFile("file", "vazio.wav", "audio/wav", new byte[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("AUDIO_EMPTY_FILE"));

        mvc.perform(multipart("/api/v1/assistant/audio")
                        .file(new MockMultipartFile("file", "notas.txt", "text/plain", "oi".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("AUDIO_UNSUPPORTED_FORMAT"));

        mvc.perform(multipart("/api/v1/assistant/audio")
                        .file(new MockMultipartFile("file", "falso.wav", "audio/wav", "isto nao e audio".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("AUDIO_INVALID_CONTENT"));

        mvc.perform(multipart("/api/v1/assistant/audio")
                        .file(new MockMultipartFile("file", "grande.wav", "audio/wav", new byte[2048])))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("AUDIO_FILE_TOO_LARGE"));

        mvc.perform(multipart("/api/v1/assistant/audio")).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ transversais

    @Test
    void auditsApiRequestsWithoutStoringQueryStrings() throws Exception {
        mvc.perform(get("/api/v1/transactions").param("category", "SegredoFinanceiro")).andExpect(status().isOk());

        Integer audited = jdbc.queryForObject(
                "select count(*) from audit_logs where path = '/api/v1/transactions' and http_method = 'GET' and status = 200",
                Integer.class);
        Integer leaked = jdbc.queryForObject(
                "select count(*) from audit_logs where path like '%SegredoFinanceiro%'", Integer.class);
        assertThat(audited).isGreaterThanOrEqualTo(1);
        assertThat(leaked).isZero();
    }

    @Test
    void unknownRoutesAndMethodsUseTheStandardErrorFormat() throws Exception {
        mvc.perform(get("/api/v1/nao-existe")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get("/api/v1/assistant/chat")).andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void servesUiOpenApiDocsAndHealth() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/transactions']").exists());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void addsSecurityHeaders() throws Exception {
        mvc.perform(get("/api/v1/assistant/status"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cache-Control", "no-store"));
    }
}
