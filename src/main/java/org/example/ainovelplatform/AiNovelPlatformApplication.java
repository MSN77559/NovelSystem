package org.example.ainovelplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AiNovelPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiNovelPlatformApplication.class, args);
    }

}