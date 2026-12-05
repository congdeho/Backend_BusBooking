package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.Stop;import java.math.BigDecimal;
public record StopResponse(Long stopId,String code,String name,String address,BigDecimal latitude,BigDecimal longitude,Stop.Status status,Long version){}
