package com.gui.backend_enem;

import org.springframework.boot.SpringApplication;

public class TestBackendEnemApplication {

	public static void main(String[] args) {
		SpringApplication.from(BackendEnemApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
