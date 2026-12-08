package com.carrental.config;
import com.carrental.model.*; import com.carrental.repository.UserRepository; import org.springframework.beans.factory.annotation.Value; import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration; import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
public class AdminSeeder {
 @Bean CommandLineRunner seedAdmin(UserRepository repo,PasswordEncoder encoder,@Value("${app.admin.name}") String name,@Value("${app.admin.email}") String email,@Value("${app.admin.password}") String password){
  return args->{if(!repo.existsByEmail(email)){User u=new User();u.setName(name);u.setEmail(email);u.setPassword(encoder.encode(password));u.setRole(Role.ADMIN);repo.save(u);}};
 }
}
