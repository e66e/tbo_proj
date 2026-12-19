package com.example.thymeleaf;

import com.example.thymeleaf.entity.Address;
import com.example.thymeleaf.entity.Student;
import com.example.thymeleaf.repository.AddressRepository;
import com.example.thymeleaf.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@SpringBootApplication
@Component
@RequiredArgsConstructor
public class SpringThymeleafTemplateApplication implements CommandLineRunner {

    private final StudentRepository studentRepository;
    private final AddressRepository addressRepository;

    public static void main(String[] args) {
        SpringApplication.run(SpringThymeleafTemplateApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        this.createUser("1111");
        this.createUser("2222");
    }

    private void createUser(String name) {
        Student student = new Student();
        student.setName(name);
        student.setEmail("mail@mail.com");
        student.setBirthday(LocalDate.now());
        student.setCreatedAt(LocalDateTime.now());
        student.setUpdatedAt(LocalDateTime.now());
        Address address = new Address();
        address.setCreatedAt(LocalDateTime.now());
        address.setState("s1");
        address.setStreet("street");
        address.setCity("city");
        address.setDistrict("district");
        address.setComplement("complement");
        address.setNumber("number");
        address.setZipCode("222222-222");
        address.setStudent(student);
        student.setAddress(address);
        this.studentRepository.save(student);
        this.addressRepository.save(address);
    }
}
