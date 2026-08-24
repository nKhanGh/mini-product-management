package com.karius.authservice.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/tokens")
public class TokenStatusController {

    @GetMapping("/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyActiveToken() {
        // Authentication is completed by the resource-server filter.
    }
}
