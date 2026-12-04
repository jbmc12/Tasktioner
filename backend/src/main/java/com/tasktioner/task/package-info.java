/**
 * Tasktioner REST API: a task manager with categories, due dates, search and per-user preferences,
 * built with Spring Boot, Spring Data JPA (Hibernate) and MariaDB.
 *
 * <p>Each feature package follows the same layers: a {@code @RestController} receives the HTTP request and
 * validates its body, a {@code @Service} applies the rules inside a transaction, and a Spring Data repository
 * talks to the database. Controllers only ever receive and return DTO records, never entities.</p>
 */
package com.tasktioner.task;
