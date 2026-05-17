package com.eventbrite.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaForwardController {

    @GetMapping({"/", "/auth", "/dashboard", "/studio", "/events", "/events/{eventId}", "/{path:[^\\.]*}"})
    public String forward() {
        return "forward:/index.html";
    }
}
