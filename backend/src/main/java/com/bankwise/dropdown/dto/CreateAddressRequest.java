package com.bankwise.dropdown.dto;
import jakarta.validation.constraints.*;
public record CreateAddressRequest(
 @NotBlank @Size(max=120) String customerName,
 @NotBlank @Size(min=2,max=2) String countryCode,
 @NotBlank @Size(max=10) String stateCode,
 @NotBlank @Size(max=100) String city,
 @NotBlank @Size(max=20) String postalCode
) {}
