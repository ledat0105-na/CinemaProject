package hunglcb.example.module5.repository;

import hunglcb.example.module5.entity.DayType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DayTypeRepository extends JpaRepository<DayType, Integer> {

}
