
package com.ration.rationappointment;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AuthController {

	private final RationUserRepository repository;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public AuthController(RationUserRepository repository) {
		this.repository = repository;
	}

	// REGISTER
	@PostMapping("/register")
	public ResponseEntity<?> register(@RequestBody RationUser user) {

		if (user.getRationCardNo() == null || user.getName() == null || user.getPhone() == null
				|| user.getPassword() == null || user.getRationCardNo().isBlank() || user.getName().isBlank()
				|| user.getPhone().isBlank() || user.getPassword().isBlank()) {
			return ResponseEntity.badRequest().body(Map.of("message", "Please fill all fields"));
		}

		if (repository.existsByRationCardNo(user.getRationCardNo())) {
			return ResponseEntity.badRequest().body(Map.of("message", "Ration card already registered"));
		}

		user.setPassword(passwordEncoder.encode(user.getPassword()));
		repository.save(user);

		return ResponseEntity.ok(Map.of("message", "Registration successful", "name", user.getName(), "rationCardNo",
				user.getRationCardNo()));
	}

	// LOGIN
	@PostMapping("/login")
	public ResponseEntity<?> login(@RequestBody RationUser loginUser) {

		if (loginUser.getRationCardNo() == null || loginUser.getPassword() == null) {
			return ResponseEntity.badRequest().body(Map.of("message", "Enter ration card number and password"));
		}

		Optional<RationUser> result = repository.findByRationCardNo(loginUser.getRationCardNo());

		if (result.isEmpty() || !passwordEncoder.matches(loginUser.getPassword(), result.get().getPassword())) {
			return ResponseEntity.status(401).body(Map.of("message", "Invalid ration card number or password"));
		}

		RationUser user = result.get();

		return ResponseEntity.ok(Map.of("message", "Login successful", "name", user.getName(), "rationCardNo",
				user.getRationCardNo(), "phone", user.getPhone()));
	}
}
