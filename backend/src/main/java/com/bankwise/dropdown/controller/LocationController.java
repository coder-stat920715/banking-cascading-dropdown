package com.bankwise.dropdown.controller;
import com.bankwise.dropdown.dto.*;
import com.bankwise.dropdown.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1")
public class LocationController {
 private final LocationService service;
 public LocationController(LocationService service){this.service=service;}
 @GetMapping("/countries") public List<OptionResponse> countries(){return service.getCountries();}
 @GetMapping("/countries/{countryCode}/states") public List<OptionResponse> states(@PathVariable String countryCode){return service.getStates(countryCode);}
 @PostMapping("/customer-addresses") @ResponseStatus(HttpStatus.CREATED)
 public AddressResponse save(@Valid @RequestBody CreateAddressRequest request){return service.createAddress(request);}
}
