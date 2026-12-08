package com.carrental.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="users")
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false, unique=true) private String email;
 @Column(nullable=false) private String password;
 private String mobile, gender, address, photoUrl;
 private Integer age;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role=Role.CUSTOMER;
 private LocalDateTime createdAt=LocalDateTime.now();
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public String getName(){return name;} public void setName(String v){name=v;}
 public String getEmail(){return email;} public void setEmail(String v){email=v;}
 public String getPassword(){return password;} public void setPassword(String v){password=v;}
 public String getMobile(){return mobile;} public void setMobile(String v){mobile=v;}
 public String getGender(){return gender;} public void setGender(String v){gender=v;}
 public String getAddress(){return address;} public void setAddress(String v){address=v;}
 public String getPhotoUrl(){return photoUrl;} public void setPhotoUrl(String v){photoUrl=v;}
 public Integer getAge(){return age;} public void setAge(Integer v){age=v;}
 public Role getRole(){return role;} public void setRole(Role v){role=v;}
 public LocalDateTime getCreatedAt(){return createdAt;}
}
