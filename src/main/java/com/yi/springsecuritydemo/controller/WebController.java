package com.yi.springsecuritydemo.controller;

import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @GetMapping("/")
    public String index(@Nullable Authentication authentication, Model model) {
        model.addAttribute("user", authentication);
        return "index";
    }

    @GetMapping("/admin")
    public String admin(Authentication authentication, Model model) {
        model.addAttribute("user", authentication);
        return "admin";
    }

}
