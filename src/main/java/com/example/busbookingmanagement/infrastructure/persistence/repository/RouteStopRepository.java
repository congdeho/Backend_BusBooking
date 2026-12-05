package com.example.busbookingmanagement.infrastructure.persistence.repository;
import com.example.busbookingmanagement.domain.model.RouteStop;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface RouteStopRepository extends JpaRepository<RouteStop,Long>{List<RouteStop> findByRouteRouteIdOrderBySequenceNumber(Long routeId);void deleteByRouteRouteId(Long routeId);}
