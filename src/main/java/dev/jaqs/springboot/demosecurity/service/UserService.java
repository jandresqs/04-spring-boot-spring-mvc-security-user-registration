package dev.jaqs.springboot.demosecurity.service;

import dev.jaqs.springboot.demosecurity.entity.User;
import dev.jaqs.springboot.demosecurity.user.WebUser;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {

	public User findByUserName(String userName);

	void save(WebUser webUser);

}
