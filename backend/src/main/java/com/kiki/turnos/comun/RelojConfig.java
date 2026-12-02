package com.kiki.turnos.comun;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class RelojConfig {
    @Bean
    Clock reloj() { return Clock.systemUTC(); }
}
