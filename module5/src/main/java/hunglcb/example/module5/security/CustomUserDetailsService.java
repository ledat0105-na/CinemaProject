package hunglcb.example.module5.security;

import hunglcb.example.module5.entity.Staff;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.StaffRepository;
import hunglcb.example.module5.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final StaffRepository staffRepository;

@Override
public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {

    Optional<User> userOpt =
            userRepository.findByUsernameOrEmail(usernameOrEmail, usernameOrEmail);

    if (userOpt.isPresent()) {
        return new CustomUserDetails(userOpt.get());
    }

    return staffRepository.findByUsernameOrEmail(usernameOrEmail, usernameOrEmail)
            .map(CustomStaffDetails::new)
            .orElseThrow(() ->
                    new UsernameNotFoundException("User/Staff not found with: " + usernameOrEmail)
            );
}

}