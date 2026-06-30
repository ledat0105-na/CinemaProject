package hunglcb.example.module5.security;

import hunglcb.example.module5.entity.Staff;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomStaffDetails implements UserDetails {

    private final Staff staff;

    public CustomStaffDetails(Staff staff) {
        this.staff = staff;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Giả sử trong DB role.name là "ROLE_STAFF"
        return List.of(new SimpleGrantedAuthority(staff.getRole().getName()));
    }

    @Override
    public String getPassword() {
        return staff.getPassword();
    }

    @Override
    public String getUsername() {
        return staff.getUsername();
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
        return Boolean.TRUE.equals(staff.getActive());
    }

    // Optional getters
    public String getFullName() {
        return staff.getFullName();
    }

    public Integer getId() {
        return staff.getId();
    }

    public Staff getStaff() {
        return staff;
    }

    public String getAvatarUrl() {
        return staff.getAvatarUrl();
    }
}
