package com.example.backend.controller;

import java.util.Comparator;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.entity.UserStatus;
import com.example.backend.repository.UserRepository;

@RestController
@RequestMapping("/api/admin/billing/contacts")
public class AdminBillingContactController {
	private final UserRepository users;

	public AdminBillingContactController(UserRepository users) { this.users = users; }

	@GetMapping
	public ContactDirectory contacts() {
		return new ContactDirectory(list(Role.CLIENT), list(Role.COACH));
	}

	private List<Contact> list(Role role) {
		return users.findAllByRoleAndStatusAndArchivedFalse(role, UserStatus.ACTIVE).stream()
				.sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
				.map(user -> new Contact(user.getName(), user.getEmail()))
				.toList();
	}

	public record ContactDirectory(List<Contact> clients, List<Contact> coaches) {}
	public record Contact(String name, String email) {}
}
