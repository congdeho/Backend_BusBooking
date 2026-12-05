package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.Stop;
import org.springframework.data.jpa.repository.*;
public interface StopRepository extends JpaRepository<Stop,Long>,JpaSpecificationExecutor<Stop>{java.util.Optional<Stop> findByCode(String code);}
