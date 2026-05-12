package com.fadesmo.supportdesk.config;

import com.fadesmo.supportdesk.user.Role;
import com.fadesmo.supportdesk.user.User;
import com.fadesmo.supportdesk.user.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class BootstrapAdmin implements ApplicationRunner {

    private final BootstrapProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;

    public BootstrapAdmin(BootstrapProperties properties, PasswordEncoder passwordEncoder, UserRepository userRepository) {
        this.properties = properties;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(properties.adminEmail()) || !StringUtils.hasText(properties.adminPassword())) {
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(properties.adminEmail())) {
            return;
        }

        String fullName = StringUtils.hasText(properties.adminFullName())
                ? properties.adminFullName()
                : "SupportDesk Admin";
        User admin = new User(
                fullName,
                properties.adminEmail().toLowerCase(),
                passwordEncoder.encode(properties.adminPassword()),
                Role.ADMIN);
        userRepository.save(admin);
    }
}
