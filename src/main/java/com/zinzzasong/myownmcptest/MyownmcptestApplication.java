package com.zinzzasong.myownmcptest;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class MyownmcptestApplication {

	public static void main(String[] args) {
		SpringApplication.run(MyownmcptestApplication.class, args);
	}

	@Bean
	public ToolCallbackProvider toolCallbackProvider(DevUtilityTools devUtilityTools) {
		return MethodToolCallbackProvider.builder()
				.toolObjects(devUtilityTools)
				.build();
	}

}
