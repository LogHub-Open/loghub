package io.loghub.loghub_api.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Map;

/** Serve a SPA (ui/dist, copiada para classpath:/static pelo Dockerfile). */
@Controller
public class UiController {

    private final ObjectMapper objectMapper;
    private final String apiKey;

    public UiController(ObjectMapper objectMapper, @Value("${loghub.api.key}") String apiKey) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
    }

    // ponytail: só rotas de um segmento; a UI ainda não tem router. Amplie o padrão quando tiver.
    @GetMapping("/{path:[^.]*}")
    public String spa() {
        return "forward:/index.html";
    }

    // ponytail: dívida até a Fase 3 (login). Entrega a chave global ao navegador, como o
    // env-config.js do nginx fazia. Sai quando a UI autenticar por sessão.
    @GetMapping(value = "/env-config.js", produces = "application/javascript")
    public ResponseEntity<String> envConfig() throws JsonProcessingException {
        String env = objectMapper.writeValueAsString(Map.of("LOGHUB_API_KEY", apiKey));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())
                .body("window.__ENV__ = " + env + ";\n");
    }
}
