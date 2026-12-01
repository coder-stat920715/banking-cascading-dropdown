package com.bankwise.dropdown.repository;
import com.bankwise.dropdown.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CountryRepository extends JpaRepository<Country,Long> {
 List<Country> findAllByActiveTrueOrderByNameAsc();
 Optional<Country> findByCodeAndActiveTrue(String code);
}
