package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.PendingUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PendingUserRepository extends JpaRepository<PendingUser, Integer> {
    Optional<PendingUser> findTopByEmailOrderByIdDesc(String email);
}

