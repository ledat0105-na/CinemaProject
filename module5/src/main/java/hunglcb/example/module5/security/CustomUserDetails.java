package hunglcb.example.module5.security;

import hunglcb.example.module5.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public class CustomUserDetails implements UserDetails, OAuth2User {

    private final User user;
    private Map<String, Object> attributes; // chỉ dùng khi login OAuth2 (Google)

    public CustomUserDetails(User user) {
        this.user = user;
    }

    public CustomUserDetails(User user, Map<String, Object> attributes) {
        this.user = user;
        this.attributes = attributes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        String roleName = user.getRole().getName();
        return List.of(new SimpleGrantedAuthority(roleName));
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return Boolean.TRUE.equals(user.getActive());
    }


    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    // principal.name (dùng trong OAuth2)
    @Override
    public String getName() {
        // có thể trả về fullName, email, hoặc id tuỳ bạn
        if (user.getFullName() != null) {
            return user.getFullName();
        }
        return user.getEmail();
    }


    public String getFullName() {
        return user.getFullName();
    }

    public int getPoint() {
        return user.getLoyaltyPoints() == null ? 0 : user.getLoyaltyPoints();
    }

    public User getUser() {
        return user;
    }

    public Integer getId() {
        return user.getId();
    }

    public String getAvatarUrl() {
        return user.getAvatarUrl();
    }


}
