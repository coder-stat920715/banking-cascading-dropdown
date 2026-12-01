package com.bankwise.dropdown.entity;
import jakarta.persistence.*;
@Entity @Table(name="customer_address")
public class CustomerAddress {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String customerName;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="country_id",nullable=false) private Country country;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="state_id",nullable=false) private State state;
 @Column(nullable=false) private String city;
 @Column(nullable=false) private String postalCode;
 protected CustomerAddress() {}
 public CustomerAddress(String n,Country c,State s,String city,String postal){this.customerName=n;this.country=c;this.state=s;this.city=city;this.postalCode=postal;}
 public Long getId(){return id;} public String getCustomerName(){return customerName;}
 public Country getCountry(){return country;} public State getState(){return state;}
 public String getCity(){return city;} public String getPostalCode(){return postalCode;}
}
