package com.example.busbookingmanagement.infrastructure.persistence.repository;

import com.example.busbookingmanagement.domain.model.DriverDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DriverDocumentRepository extends JpaRepository<DriverDocument, Long> {
    List<DriverDocument> findByDriverDriverIdOrderByExpiryDateAsc(Long driverId);
}
