package com.carrental.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity @Table(name="cars")
public class Car {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false) private String company;
 @Column(nullable=false) private Integer seats;
 private Boolean ac=true;
 @Column(nullable=false) private String fuelType;
 @Column(nullable=false) private String transmission;
 @Column(nullable=false, precision=10, scale=2) private BigDecimal pricePerDay;
 @Column(length=1000) private String imageUrl;
 @Column(length=2000) private String description;
 private Boolean active=true;
 private LocalDateTime createdAt=LocalDateTime.now();
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public String getName(){return name;} public void setName(String v){name=v;}
 public String getCompany(){return company;} public void setCompany(String v){company=v;}
 public Integer getSeats(){return seats;} public void setSeats(Integer v){seats=v;}
 public Boolean getAc(){return ac;} public void setAc(Boolean v){ac=v;}
 public String getFuelType(){return fuelType;} public void setFuelType(String v){fuelType=v;}
 public String getTransmission(){return transmission;} public void setTransmission(String v){transmission=v;}
 public BigDecimal getPricePerDay(){return pricePerDay;} public void setPricePerDay(BigDecimal v){pricePerDay=v;}
 public String getImageUrl(){return imageUrl;} public void setImageUrl(String v){imageUrl=v;}
 public String getDescription(){return description;} public void setDescription(String v){description=v;}
 public Boolean getActive(){return active;} public void setActive(Boolean v){active=v;}
 public LocalDateTime getCreatedAt(){return createdAt;}
}
