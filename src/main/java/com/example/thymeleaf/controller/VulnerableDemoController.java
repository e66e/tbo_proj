package com.example.thymeleaf.controller;

import com.example.thymeleaf.entity.Student;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Date;
import java.sql.Timestamp;
import java.util.List;

@RestController
@RequiredArgsConstructor
class VulnerableDemoController {

    private static final Logger log4jLogger = LogManager.getLogger(VulnerableDemoController.class);
    private final JdbcTemplate jdbcTemplate;

    {
        System.out.println(LoggerFactory.getILoggerFactory()
                .getClass()
                .getName());
    }

    // SQL INJECTION
    @GetMapping("/demo/search")
    List<Student> searchStudent(@RequestParam String name) {
        String sql = "SELECT id, name, email, birthday, created_at, updated_at FROM student WHERE name = '" + name + "'";

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Student student = new Student();
            student.setId(rs.getString("id"));
            student.setName(rs.getString("name"));
            student.setEmail(rs.getString("email"));

            Date birthday = rs.getDate("birthday");
            student.setBirthday(birthday != null ? birthday.toLocalDate() : null);

            Timestamp createdAt = rs.getTimestamp("created_at");
            student.setCreatedAt(createdAt != null ? createdAt.toLocalDateTime() : null);

            Timestamp updatedAt = rs.getTimestamp("updated_at");
            student.setUpdatedAt(updatedAt != null ? updatedAt.toLocalDateTime() : null);

            return student;
        });
    }

    @GetMapping("/demo/log")
    public ResponseEntity<String> logMessage(@RequestParam(defaultValue = "test") String msg) {
        log4jLogger.error("Otrzymano wiadomość: {}", msg);
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .body("Zalogowano");
    }
}
