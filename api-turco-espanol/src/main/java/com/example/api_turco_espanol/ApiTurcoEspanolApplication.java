package com.example.api_turco_espanol;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "TurcoEspañol Kids API", version = "v1",
	description = "Diccionario español-turco y administración del vocabulario educativo."))
public class ApiTurcoEspanolApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiTurcoEspanolApplication.class, args);
	}

}
