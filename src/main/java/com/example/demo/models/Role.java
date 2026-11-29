package com.example.demo.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

/*
@Entity
@Table(name = "roles")
*/
public class Role {
  /*   
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Name is mandatory")    
    @Size(max = 100)
    @Column(nullable = false, unique = true, length = 100)
    private String name;
    
    @NotBlank(message = "Description is mandatory")    
    @Size(max = 500)
    @Column(nullable = false, length = 500)
    private String description;
    
    
    @OneToMany(mappedBy = "user")
    private List<User> users = new ArrayList<>();
    
*/
}
