package com.example.demo.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/proveedor")
public class SupplierController {

    @GetMapping("/tours")
    public String gestionarTours() {
        return "proveedor/gestionar-tours";
    }
}
