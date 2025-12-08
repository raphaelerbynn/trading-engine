package io.turntabl.tlc.marketdata;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MarketDataApplication {

	public static void main(String[] args) throws InterruptedException {
		SpringApplication.run(MarketDataApplication.class, args);
	}
}
