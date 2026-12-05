package ru.otus.java.pro.homeworks.homework18.datastore;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DatastoreApplication {
    public static void main(String[] args) {
        var application = new SpringApplication(DatastoreApplication.class);
        application.setWebApplicationType(WebApplicationType.REACTIVE);
        application.setDefaultProperties(Map.of("spring.config.additional-location", "classpath:/homework18/datastore/"));
        application.run(args);
    }
}