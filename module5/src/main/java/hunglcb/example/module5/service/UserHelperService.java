package hunglcb.example.module5.service;

import hunglcb.example.module5.entity.User;
import hunglcb.example.module5.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserHelperService {
    
    @Autowired
    private UserRepository userRepository;
    
    /**
     * Lấy user ID từ session (tạm thời, sẽ thay bằng Spring Security sau)
     */
    public Optional<Integer> getCurrentUserId(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj instanceof Integer) {
            return Optional.of((Integer) userIdObj);
        }
        return Optional.empty();
    }
    
    /**
     * Lấy user từ session
     */
    public Optional<User> getCurrentUser(HttpSession session) {
        Optional<Integer> userIdOpt = getCurrentUserId(session);
        if (userIdOpt.isPresent()) {
            return userRepository.findById(userIdOpt.get());
        }
        return Optional.empty();
    }
    
    /**
     * Set user vào session (dùng khi login)
     */
    public void setCurrentUser(HttpSession session, User user) {
        session.setAttribute("userId", user.getId());
        session.setAttribute("username", user.getUsername());
    }
}

