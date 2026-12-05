package com.example.busbookingmanagement.application.service;

import com.example.busbookingmanagement.application.dto.request.RouteRequest;
import com.example.busbookingmanagement.application.dto.response.RouteResponse;
import java.util.List;

public interface RouteService {
    List<RouteResponse> getAllRoutes();
    RouteResponse getRouteById(Long id);
    RouteResponse createRoute(RouteRequest request);
    RouteResponse updateRoute(Long id, RouteRequest request);
    void deleteRoute(Long id);
    List<RouteResponse> findByStartAndEnd(String startPoint, String endPoint);
}
