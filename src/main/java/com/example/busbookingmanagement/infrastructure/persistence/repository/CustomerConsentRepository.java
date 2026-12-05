package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.CustomerConsent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface CustomerConsentRepository extends JpaRepository<CustomerConsent, Long> {
    List<CustomerConsent> findByUserUserIdOrderByCapturedAtDesc(Long userId);
    Optional<CustomerConsent> findByUserUserIdAndType(Long userId, CustomerConsent.Type type);
}
