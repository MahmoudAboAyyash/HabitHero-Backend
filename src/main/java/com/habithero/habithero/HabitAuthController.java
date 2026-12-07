package com.habithero.habithero;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "${app.frontend-origin:https://habithero-frontend.onrender.com}")
class HabitAuthController {

    private final HabitAuth auth;

    HabitAuthController(HabitAuth auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    ResponseEntity<HabitAuth.SessionView> register(@RequestBody Credentials credentials) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(auth.register(credentials.username(), credentials.password()));
    }

    @PostMapping("/login")
    ResponseEntity<HabitAuth.SessionView> login(@RequestBody Credentials credentials) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(auth.login(credentials.username(), credentials.password()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        auth.logout(authorization);
    }

    record Credentials(String username, String password) {
    }
}
