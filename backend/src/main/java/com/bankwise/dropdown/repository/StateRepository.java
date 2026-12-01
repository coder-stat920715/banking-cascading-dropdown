package com.bankwise.dropdown.repository;
import com.bankwise.dropdown.entity.State;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface StateRepository extends JpaRepository<State,Long> {
 List<State> findAllByCountry_CodeAndActiveTrueOrderByNameAsc(String countryCode);
 Optional<State> findByCodeAndCountry_CodeAndActiveTrue(String stateCode,String countryCode);
}
