package br.senai.minha_sala.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RelogioConfig {
    /** Relógio do sistema; isolado em um bean para que os testes possam fixar o momento atual. */
    @Bean
    public Clock relogio() {
        return Clock.systemUTC();
    }
}
