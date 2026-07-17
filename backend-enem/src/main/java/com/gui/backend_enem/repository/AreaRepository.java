package com.gui.backend_enem.repository;

import com.gui.backend_enem.domain.Area;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AreaRepository extends JpaRepository<Area, Long> {
  Optional<Area> findByValue(String value);
}
