package com.carrental.service;
import com.carrental.model.User; import com.carrental.repository.UserRepository; import org.springframework.security.core.context.SecurityContextHolder; import org.springframework.stereotype.Service;
@Service public class CurrentUserService {
 private final UserRepository users; public CurrentUserService(UserRepository users){this.users=users;}
 public User get(){String email=(String)SecurityContextHolder.getContext().getAuthentication().getPrincipal();return users.findByEmail(email).orElseThrow();}
}
