package com.example.demo.controller;

import com.example.demo.service.SummeriseService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SummeriseController {
    private SummeriseService summeriseService;



    public SummeriseController(SummeriseService summeriseService)
    {
        this.summeriseService=summeriseService;
    }
    @PostMapping("/summerise")
    public String summerise(@RequestBody String ticket)
    {
        return summeriseService.summerise(ticket);
    }
}
