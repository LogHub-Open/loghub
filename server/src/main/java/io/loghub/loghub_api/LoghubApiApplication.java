package io.loghub.loghub_api;

import io.loghub.loghub_api.controller.LogController;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@OpenAPIDefinition(
		info = @Info(title = "LogHub API", version = "1",
				description = "Ingestão (POST /api/logs) com a chave da aplicação; o resto com a sessão do admin."),
		security = @SecurityRequirement(name = LoghubApiApplication.SESSION))
@SecurityScheme(name = LoghubApiApplication.API_KEY, type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER,
		paramName = "X-API-KEY", description = "Chave da aplicação, criada na tela Aplicações.")
@SecurityScheme(name = LoghubApiApplication.SESSION, type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.COOKIE,
		paramName = "JSESSIONID", description = "Sessão do admin, criada por POST /api/auth/login.")
@EnableScheduling
public class LoghubApiApplication {

	public static final String API_KEY = "apiKey";
	public static final String SESSION = "session";

	/** O corpo de POST /api/logs também aceita um array: as anotações não descrevem isso sem um tipo falso. */
	@Bean
	OpenApiCustomizer logEventBatch() {
		return api -> {
			Schema<?> batch = new ArraySchema()
					.items(new Schema<>().$ref("#/components/schemas/LogEvent"))
					.minItems(1).maxItems(LogController.MAX_EVENTS)
					.description("Lote de 1 a " + LogController.MAX_EVENTS + " eventos");
			api.getComponents().addSchemas("LogEventBatch", batch);
			api.getPaths().get("/api/logs").getPost().getRequestBody().getContent()
					.get("application/json").getSchema().addOneOfItem(new Schema<>().$ref("#/components/schemas/LogEventBatch"));
		};
	}

	public static void main(String[] args) {
		SpringApplication.run(LoghubApiApplication.class, args);
	}

}
