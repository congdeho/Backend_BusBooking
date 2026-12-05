package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.Stop;import jakarta.validation.constraints.*;import java.math.BigDecimal;
public record StopRequest(@NotBlank @Size(max=30)String code,@NotBlank @Size(max=150)String name,@NotBlank @Size(max=255)String address,@DecimalMin("-90")@DecimalMax("90")BigDecimal latitude,@DecimalMin("-180")@DecimalMax("180")BigDecimal longitude,@NotNull Stop.Status status){}
