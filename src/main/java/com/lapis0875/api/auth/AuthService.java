package com.lapis0875.api.auth;

import java.util.UUID;

import com.lapis0875.api.common.EmailAlreadyRegisteredException;
import com.lapis0875.api.security.JwtProvider;
import com.lapis0875.api.user.User;
import com.lapis0875.api.user.UserRepository;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final JwtProvider jwtProvider;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtProvider jwtProvider) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtProvider = jwtProvider;
	}

	@Transactional
	public UserResponse signup(SignupRequest request) {
		if (users.existsByEmail(request.email())) {
			throw new EmailAlreadyRegisteredException(request.email());
		}
		User user = users.save(new User(request.email(), passwordEncoder.encode(request.password())));
		return UserResponse.from(user);
	}

	@Transactional(readOnly = true)
	public TokenResponse login(LoginRequest request) {
		User user = users.findByEmail(request.email())
				.filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
				.orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
		return TokenResponse.bearer(jwtProvider.issue(user), jwtProvider.expiresInSeconds());
	}

	@Transactional
	public TokenResponse guest() {
		String email = "guest-" + UUID.randomUUID() + "@guest.local";
		User user = users.save(new User(email, passwordEncoder.encode(UUID.randomUUID().toString())));
		return TokenResponse.bearer(jwtProvider.issue(user), jwtProvider.expiresInSeconds());
	}
}
