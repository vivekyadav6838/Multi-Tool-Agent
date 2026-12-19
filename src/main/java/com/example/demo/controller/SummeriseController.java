package com.example.demo.controller;

import com.example.demo.service.SummeriseService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api")
public class SummeriseController {
    private SummeriseService summeriseService;



    public SummeriseController(SummeriseService summeriseService)
    {
        this.summeriseService=summeriseService;
    }
    @PostMapping(value = "/summerise", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> summerise(@RequestBody String ticket)
    {
        return summeriseService.summerise(ticket);
    }

    @PostMapping("/summerise/reset")
    public void reset()
    {
        summeriseService.clearHistory();
    }
}
