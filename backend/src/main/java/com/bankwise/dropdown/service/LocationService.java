package com.bankwise.dropdown.service;
import com.bankwise.dropdown.dto.*;
import com.bankwise.dropdown.entity.*;
import com.bankwise.dropdown.exception.ResourceNotFoundException;
import com.bankwise.dropdown.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
@Transactional(readOnly=true)
public class LocationService {
 private final CountryRepository countries; private final StateRepository states;
 private final CustomerAddressRepository addresses;
 public LocationService(CountryRepository c,StateRepository s,CustomerAddressRepository a){countries=c;states=s;addresses=a;}
 public List<OptionResponse> getCountries(){
  return countries.findAllByActiveTrueOrderByNameAsc().stream().map(c->new OptionResponse(c.getCode(),c.getName())).toList();
 }
 public List<OptionResponse> getStates(String code){
  String countryCode=code.toUpperCase();
  if(countries.findByCodeAndActiveTrue(countryCode).isEmpty()) throw new ResourceNotFoundException("Country not found: "+countryCode);
  return states.findAllByCountry_CodeAndActiveTrueOrderByNameAsc(countryCode).stream()
   .map(s->new OptionResponse(s.getCode(),s.getName())).toList();
 }
 @Transactional
 public AddressResponse createAddress(CreateAddressRequest r){
  String cc=r.countryCode().toUpperCase(), sc=r.stateCode().toUpperCase();
  Country country=countries.findByCodeAndActiveTrue(cc)
   .orElseThrow(()->new ResourceNotFoundException("Country not found: "+cc));
  State state=states.findByCodeAndCountry_CodeAndActiveTrue(sc,cc)
   .orElseThrow(()->new IllegalArgumentException("State "+sc+" does not belong to country "+cc));
  CustomerAddress a=addresses.save(new CustomerAddress(r.customerName().trim(),country,state,r.city().trim(),r.postalCode().trim()));
  return new AddressResponse(a.getId(),a.getCustomerName(),cc,country.getName(),sc,state.getName(),a.getCity(),a.getPostalCode());
 }
}
