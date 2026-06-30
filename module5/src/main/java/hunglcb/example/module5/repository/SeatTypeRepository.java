package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.SeatType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatTypeRepository extends JpaRepository<SeatType, Integer> {
     SeatType findByName(String name);
}
