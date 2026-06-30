package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.UserRequest;
import hunglcb.example.module5.entity.PendingUser;
import hunglcb.example.module5.repository.PendingUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PendingUserService {
    private final PendingUserRepository repo;
    private final ObjectMapper objectMapper;

    @Transactional
    public void save(UserRequest req) {
        PendingUser p = PendingUser.builder()
                .email(req.getEmail())
                .payloadJson(toJson(req))
                .expiryDate(LocalDateTime.now().plusMinutes(10))
                .build();
        repo.save(p);
    }

    public UserRequest getOrThrow(String email) {
        PendingUser p = repo.findTopByEmailOrderByIdDesc(email)
                .orElseThrow(() -> new IllegalArgumentException("Pending not found"));
        if (p.getExpiryDate().isBefore(LocalDateTime.now()))
            throw new IllegalArgumentException("Pending expired");
        return fromJson(p.getPayloadJson());
    }

    private String toJson(UserRequest req) {
        try { return objectMapper.writeValueAsString(req); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
    private UserRequest fromJson(String json) {
        try { return objectMapper.readValue(json, UserRequest.class); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
}

