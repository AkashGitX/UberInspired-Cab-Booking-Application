package com.akash.uberinspiredcabservice.security;

import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.entity.User;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import com.akash.uberinspiredcabservice.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final DriverRepository driverRepository;

    public CustomUserDetailsService(UserRepository userRepository,
                                    DriverRepository driverRepository) {
        this.userRepository = userRepository;
        this.driverRepository = driverRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // First try User table
        var userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            return new org.springframework.security.core.userdetails.User(
                    user.getEmail(),
                    user.getPassword(),
                    user.getEnabled(),
                    true,
                    true,
                    user.getAccountNonLocked(),
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
            );
        }

        // Then try Driver table
        var driverOpt = driverRepository.findByEmail(email);
        if (driverOpt.isPresent()) {
            Driver driver = driverOpt.get();
            return new org.springframework.security.core.userdetails.User(
                    driver.getEmail(),
                    driver.getPassword(),
                    driver.getEnabled(),
                    true,
                    true,
                    driver.getAccountNonLocked(),
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + driver.getRole().name()))
            );
        }

        throw new UsernameNotFoundException("User not found with email: " + email);
    }
}
