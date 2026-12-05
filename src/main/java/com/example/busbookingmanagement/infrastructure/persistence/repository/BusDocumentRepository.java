package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.BusDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface BusDocumentRepository extends JpaRepository<BusDocument, Long> { List<BusDocument> findByBusBusIdOrderByExpiryDateAsc(Long busId); }
