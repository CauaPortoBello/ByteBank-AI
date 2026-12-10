package dio.budgeting.infrastructure.http;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@SpringBootTest(properties = {
        "bytebank.rate-limit.enabled=true",
        "bytebank.rate-limit.requests-per-minute=1000",
        "bytebank.rate-limit.ai-requests-per-minute=2"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RateLimitIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void limitsAssistantEndpointsMoreStrictlyThanTheRest() throws Exception {
        mvc.perform(get("/api/v1/assistant/status")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/assistant/status")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/assistant/status")).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));

        mvc.perform(get("/api/v1/transactions")).andExpect(status().isOk());
    }
}
