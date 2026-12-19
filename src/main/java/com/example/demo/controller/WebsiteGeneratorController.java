package com.example.demo.controller;

import com.example.demo.service.SummeriseService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;



import com.example.demo.service.WebsiteGeneratorService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class WebsiteGeneratorController
 {
    private WebsiteGeneratorService websiteGeneratorService;



    public WebsiteGeneratorController(WebsiteGeneratorService websiteGeneratorService)
    {
        this.websiteGeneratorService=websiteGeneratorService;
    }
    @PostMapping("/website")
    public String summerise(@RequestBody String ticket)
    {
        return websiteGeneratorService.summerise(ticket);
    }

    @PostMapping("/website/reset")
    public void reset()
    {
        websiteGeneratorService.clearHistory();
    }
}

