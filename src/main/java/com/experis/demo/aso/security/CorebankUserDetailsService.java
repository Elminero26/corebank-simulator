package com.experis.demo.aso.security;

import com.experis.demo.aso.security.entity.UserEntity;
import com.experis.demo.aso.security.repository.UserRepository;
import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CorebankUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	public CorebankUserDetailsService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		UserEntity entity = userRepository.findByUsername(username)
				.orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + username));

		List<SimpleGrantedAuthority> authorities = entity.getRoles().stream()
				.map(SimpleGrantedAuthority::new)
				.toList();

		return User.builder()
				.username(entity.getUsername())
				.password(entity.getPassword())
				.authorities(authorities)
				.disabled(!entity.isEnabled())
				.build();
	}

}
