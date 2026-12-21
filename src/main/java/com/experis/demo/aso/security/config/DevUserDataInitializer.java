package com.experis.demo.aso.security.config;

import com.experis.demo.aso.security.entity.UserEntity;
import com.experis.demo.aso.security.repository.UserRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("!postgres")
public class DevUserDataInitializer implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public DevUserDataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(ApplicationArguments args) {
		OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

		if (!userRepository.existsByUsername("user")) {
			userRepository.save(new UserEntity(
					"user",
					passwordEncoder.encode("user123"),
					Set.of("ROLE_USER"),
					true,
					now
			));
		}

		if (!userRepository.existsByUsername("admin")) {
			userRepository.save(new UserEntity(
					"admin",
					passwordEncoder.encode("admin123"),
					Set.of("ROLE_ADMIN", "ROLE_USER"),
					true,
					now
			));
		}
	}

}
