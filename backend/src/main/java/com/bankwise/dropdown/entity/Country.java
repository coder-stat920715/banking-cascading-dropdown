package com.bankwise.dropdown.entity;
import jakarta.persistence.*;
@Entity @Table(name="country")
public class Country {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false, unique=true, length=2) private String code;
 @Column(nullable=false, unique=true) private String name;
 @Column(nullable=false) private boolean active=true;
 protected Country() {}
 public Long getId(){return id;} public String getCode(){return code;}
 public String getName(){return name;} public boolean isActive(){return active;}
}
