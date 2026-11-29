package com.example.demo.controllers;

import com.example.demo.dtos.RegisterTourDTO;
import com.example.demo.models.Supplier;
import com.example.demo.models.User;
import com.example.demo.services.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class TourController {
    
    private final UserService userService;

    public TourController(UserService userService) {
        this.userService = userService;
    }
    


/*
    @PostMapping("/tours/create")
    public String createTour(
            @Valid @ModelAttribute("registerTour") RegisterTourDTO dto,
            BindingResult result,
            Authentication auth) {

        if (result.hasErrors()) {
            return "tours/create";
        }

        String email = auth.getName();

        User user = userService.getByEmail(email);
        
        /*

        Supplier supplier = supplierService.getByUser(user);

        tourService.createTour(dto, supplier);


        return "redirect:/tours";
    }
*/
}
