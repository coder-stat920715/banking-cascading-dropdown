package com.bankwise.dropdown.entity;
import jakarta.persistence.*;
@Entity @Table(name="state", uniqueConstraints=@UniqueConstraint(name="uk_state_country_code",columnNames={"country_id","code"}))
public class State {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=10) private String code;
 @Column(nullable=false) private String name;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="country_id",nullable=false) private Country country;
 @Column(nullable=false) private boolean active=true;
 protected State() {}
 public Long getId(){return id;} public String getCode(){return code;}
 public String getName(){return name;} public Country getCountry(){return country;}
}
