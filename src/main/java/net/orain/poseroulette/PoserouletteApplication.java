package net.orain.poseroulette;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class PoserouletteApplication {

	public static void main(String[] args) {
		SpringApplication.run(PoserouletteApplication.class, args);
	}

}
