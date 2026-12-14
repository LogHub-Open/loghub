package io.loghub.loghub_api.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serve a SPA (ui/dist, copiada para classpath:/static pelo Dockerfile). */
@Controller
public class UiController {

    // ponytail: só rotas de um segmento; a UI ainda não tem router. Amplie o padrão quando tiver.
    @GetMapping("/{path:[^.]*}")
    public String spa() {
        return "forward:/index.html";
    }
}
