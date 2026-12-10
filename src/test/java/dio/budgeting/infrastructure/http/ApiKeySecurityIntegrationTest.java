package dio.budgeting.infrastructure.http;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@SpringBootTest(properties = "bytebank.security.api-key=chave-de-teste-123")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiKeySecurityIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void requiresTheApiKeyOnApiEndpointsOnly() throws Exception {
        mvc.perform(get("/api/v1/assistant/status")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(get("/api/v1/assistant/status").header("X-API-Key", "errada")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/assistant/status").header("X-API-Key", "chave-de-teste-123")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
