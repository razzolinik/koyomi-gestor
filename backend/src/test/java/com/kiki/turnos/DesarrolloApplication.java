package com.kiki.turnos;

import com.kiki.turnos.soporte.PostgresDePrueba;
import org.springframework.boot.SpringApplication;

import java.nio.file.Path;

/**
 * Levanta la API para desarrollo sin instalar nada: Postgres embebido y datos de demo.
 * ./mvnw spring-boot:test-run
 */
public class DesarrolloApplication {
    public static void main(String[] args) {
        var datos = Path.of(System.getProperty("user.home"), ".turnos-dev", "pgdata");
        var pg = PostgresDePrueba.embebido(datos, 54329);
        pg.propiedades().forEach(System::setProperty);
        System.setProperty("spring.profiles.active", "dev");
        SpringApplication.run(TurnosApplication.class, args);
    }
}
