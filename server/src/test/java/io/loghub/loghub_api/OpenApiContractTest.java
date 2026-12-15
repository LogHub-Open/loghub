package io.loghub.loghub_api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * contract/openapi.json é gerado do código. Mudou a API? Regere com
 * {@code mvn test -Dtest=OpenApiContractTest -Dopenapi.write=true} e commite o arquivo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiContractTest {

    static final Path SPEC = Path.of("../contract/openapi.json");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void committedSpecMatchesGeneratedSpec() throws Exception {
        ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        String body = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        ObjectNode spec = (ObjectNode) mapper.readTree(body);
        spec.remove("servers"); // depende do host da request
        String generated = mapper.writeValueAsString(spec) + "\n";

        if (Boolean.getBoolean("openapi.write")) {
            Files.writeString(SPEC, generated);
        }
        assertThat(Files.readString(SPEC))
                .as("contract/openapi.json está desatualizado: rode com -Dopenapi.write=true")
                .isEqualTo(generated);
    }
}
