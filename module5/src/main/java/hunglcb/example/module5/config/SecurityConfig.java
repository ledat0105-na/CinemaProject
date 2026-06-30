package hunglcb.example.module5.config;

import hunglcb.example.module5.repository.UserRepository;
import hunglcb.example.module5.service.CustomOAuth2UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;


@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomOAuth2UserService customOAuth2UserService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .ignoringRequestMatchers("/logout")
                        .ignoringRequestMatchers("/staff/booking/create")
                        .ignoringRequestMatchers("/webhook/sepay")
                        .ignoringRequestMatchers("/admin/change-password")
                        .ignoringRequestMatchers("/admin/staffs/**")
                        .ignoringRequestMatchers("/admin/movies/**")
                        .ignoringRequestMatchers("/admin/promotions/**")
                        .ignoringRequestMatchers("/staff/ticket-info/**")
                )
//                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/images/**",
                                "/auth/**", "/register/**", "/login","/forgot-password","/reset-password","/check-role","/oauth2","/promotions/**", "/home","/","/detail/**","/uploads/**","/webhook/**").permitAll()
                        // Cho phép STAFF và ADMIN truy cập các trang admin cụ thể
                        .requestMatchers("/admin/change-password", "/admin/stats/**").hasAnyAuthority("ROLE_STAFF", "ROLE_ADMIN")
                        // Tất cả các trang admin khác chỉ dành cho ADMIN
                        .requestMatchers("/admin/**").hasAuthority("ROLE_ADMIN")
                        .requestMatchers("/staff/**").hasAnyAuthority("ROLE_STAFF", "ROLE_ADMIN")
                        .requestMatchers("/profile/**").hasAnyAuthority("ROLE_USER", "ROLE_STAFF", "ROLE_ADMIN")
                        .requestMatchers("/my-promotions", "/change-password", "/account/change-password").authenticated()
                        .anyRequest().hasAnyAuthority("ROLE_USER", "ROLE_ADMIN", "ROLE_STAFF")
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/check-role", true)
//                        .successHandler(customSuccessHandler)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .oauth2Login(oauth -> oauth
                        .loginPage("/login")
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(customOAuth2UserService)
                        )
                        .defaultSuccessUrl("/check-role", true)
//                        .successHandler(customSuccessHandler)
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .permitAll()
                );

        return http.build();
    }

    @Bean
    public CommandLineRunner printEncodedPassword(PasswordEncoder passwordEncoder) {
        return args -> {
            String raw = "123456";
            String encoded = passwordEncoder.encode(raw);
            System.out.println("ENCODED PASSWORD FOR 123456 = " + encoded);
        };
    }
}
