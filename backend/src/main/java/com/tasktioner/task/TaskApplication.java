package com.tasktioner.task;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Tasktioner REST API.
 *
 * <p>{@code @SpringBootApplication} does three things:</p>
 * <ul>
 *   <li>scans this package and its sub-packages ({@code auth}, {@code user}, {@code category}, {@code tasks},
 *       {@code config}, {@code common}) for controllers, services, repositories and configuration;</li>
 *   <li>turns on Spring Boot autoconfiguration: embedded Tomcat on port 8080, the MariaDB data source,
 *       Hibernate (JPA), Jackson for JSON and Spring Security;</li>
 *   <li>reads {@code application.properties} for the database, token and CORS settings.</li>
 * </ul>
 */
@SpringBootApplication
public class TaskApplication {

    /** Created by Spring Boot; the application starts from {@link #main(String[])}. */
    public TaskApplication() {
    }

    /**
     * Starts the Spring context and the embedded web server.
     *
     * @param args command-line arguments, forwarded to Spring (for example {@code --server.port=9090})
     */
    public static void main(String[] args) {
        SpringApplication.run(TaskApplication.class, args);
    }
}
