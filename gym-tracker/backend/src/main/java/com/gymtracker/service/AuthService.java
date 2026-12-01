package com.gymtracker.service;

import com.gymtracker.dto.AuthRequest;
import com.gymtracker.dto.AuthResponse;
import com.gymtracker.dto.RegisterRequest;
import com.gymtracker.model.Role;
import com.gymtracker.model.User;
import com.gymtracker.profile.HealthProfile;
import com.gymtracker.profile.HealthProfileRepository;
import com.gymtracker.repository.RoleRepository;
import com.gymtracker.repository.UserRepository;
import com.gymtracker.security.JwtUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final HealthProfileRepository healthProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthService(AuthenticationManager authenticationManager,
                       UserRepository userRepository,
                       RoleRepository roleRepository,
                       HealthProfileRepository healthProfileRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtils jwtUtils) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.healthProfileRepository = healthProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.getEmail().toLowerCase().trim();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Error: Email is already registered!");
        }

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseGet(() -> roleRepository.save(new Role("ROLE_USER")));

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setFullName(req.getFullName().trim());
        user.setAge(req.getAge());
        user.setGender(req.getGender());
        user.setHeightCm(req.getHeightCm());
        user.setWeightKg(req.getWeightKg());
        user.setTargetWeightKg(req.getTargetWeightKg());
        user.setFitnessGoal(req.getFitnessGoal());
        user.setExperienceLevel(req.getExperienceLevel());
        user.setEnabled(true);
        user.addRole(userRole);

        User saved = userRepository.save(user);

        HealthProfile profile = new HealthProfile();
        profile.setUser(saved);
        profile.setAge(saved.getAge());
        profile.setGender(saved.getGender());
        profile.setHeightCm(saved.getHeightCm());
        profile.setWeightKg(saved.getWeightKg());
        profile.setTargetWeightKg(saved.getTargetWeightKg());
        profile.setFitnessGoal(saved.getFitnessGoal());
        profile.setExperienceLevel(saved.getExperienceLevel());
        profile.setPhysicalActivityScore(50);
        healthProfileRepository.save(profile);

        List<String> roles = saved.getRoles().stream().map(Role::getName).toList();
        String token = jwtUtils.generateTokenFromEmail(saved.getEmail(), saved.getId(), saved.getFullName(), roles);

        return new AuthResponse(token, saved.getId(), saved.getEmail(), saved.getFullName(), roles);
    }

    public AuthResponse authenticate(AuthRequest req) {
        String normalizedEmail = req.getEmail().toLowerCase().trim();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, req.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        List<String> roles = user.getRoles().isEmpty()
                ? List.of("ROLE_USER")
                : user.getRoles().stream().map(Role::getName).toList();

        return new AuthResponse(jwt, user.getId(), user.getEmail(), user.getFullName(), roles);
    }
}
