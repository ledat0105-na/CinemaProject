package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.Role;
import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.enums.AuthProvider;
import hunglcb.example.module5.repository.RoleRepository;
import hunglcb.example.module5.repository.UserRepository;
import hunglcb.example.module5.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository; // nếu bạn có repo cho Role

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest)
            throws OAuth2AuthenticationException {

        OAuth2User oAuth2User = super.loadUser(userRequest);
        Map<String, Object> attributes = oAuth2User.getAttributes();

        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        if (!"google".equals(registrationId)) {
            return oAuth2User;
        }

        String email = (String) attributes.get("email");
        String name = (String) attributes.get("name");
        String sub = (String) attributes.get("sub");
        String avatarUrl = (String) attributes.get("picture");

        Optional<User> existingUser = userRepository.findByEmail(email);
        if (existingUser.isPresent() && existingUser.get().getProviderId() != null) {
            User user = existingUser.get();
            user.setProviderId(sub);
            userRepository.save(user);
            return new CustomUserDetails(user, attributes);
        }
        User user = userRepository.findByEmail(email).orElseGet(() -> {
            User newUser = new User();
            newUser.setEmail(email);
            newUser.setFullName(name);
            newUser.setAuthProvider(AuthProvider.GOOGLE);
            newUser.setProviderId(sub);
            newUser.setActive(true);
            newUser.setCreatedAt(LocalDateTime.now());
            newUser.setUsername(email);
            newUser.setAvatarUrl(avatarUrl);

            Role userRole = roleRepository.findByName("ROLE_USER")
                    .orElseThrow(() -> new IllegalStateException("Role USER not found"));
            newUser.setRole(userRole);

            String membershipCode = generateUniqueMembershipCode(newUser.getPhone());
            newUser.setMembershipCode(membershipCode);

            return userRepository.save(newUser);
        });

        user.setFullName(name);
        user.setAuthProvider(AuthProvider.GOOGLE);
        user.setProviderId(sub);
        userRepository.save(user);

        return new CustomUserDetails(user, attributes);
    }

    private String generateUniqueMembershipCode(String phoneNumber) {
        if (phoneNumber != null && !phoneNumber.isBlank()) {
            String codeFromPhone = "CIN" + phoneNumber;
            if (!userRepository.existsByMembershipCode(codeFromPhone)) {
                return codeFromPhone;
            }
        }
        String code;
        do {
            code = "CIN" + generateRandomDigits(10);
        } while (userRepository.existsByMembershipCode(code));

        return code;
    }

    private String generateRandomDigits(int length) {
        StringBuilder sb = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < length; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
