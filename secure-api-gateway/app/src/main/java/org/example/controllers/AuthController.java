package org.example.controllers;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.example.dtos.ApiResponse;
import org.example.dtos.LoginDTO;
import org.example.dtos.RegisterDTO;
import org.example.dtos.TokenDTO;
import org.example.enums.Status;
import org.example.exceptions.InvalidTokenException;
import org.example.exceptions.UnauthorizedException;
import org.example.security.JwtService;
import org.example.security.PasswordService;
import org.example.services.UserServiceClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@CrossOrigin("*")
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserServiceClient userServiceClient;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private RedisTemplate redisTemplate;

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ApiResponse<TokenDTO>> signup(@RequestBody RegisterDTO registerRequest) {
        return userServiceClient.signupUser(registerRequest)
                .map(newUser -> {
                    String token = jwtService.generateToken(newUser);
                    String timestamp = jwtService.extractTimestamp(token);
                    TokenDTO tokenDetails = new TokenDTO(token, timestamp);
                    return new ApiResponse<>(Status.SUCCESS, tokenDetails, "User registered successfully");
                });
    }

    @PostMapping("/login")
    public Mono<ApiResponse<TokenDTO>> login(@RequestBody LoginDTO loginRequest) {
        return userServiceClient.getUserByEmail(loginRequest.email())
                .flatMap(user -> {
                    if (!passwordService.verifyPassword(loginRequest.password(), user.getPassword())) {
                        return Mono.error(new UnauthorizedException("Invalid credentials"));
                    }

                    String token = jwtService.generateToken(user);
                    String timestamp = jwtService.extractTimestamp(token);
                    TokenDTO tokenDetails = new TokenDTO(token, timestamp);

                    return Mono.just(new ApiResponse<>(Status.SUCCESS, tokenDetails, "Login successful"));
                });
    }

    @GetMapping("/logout")
    public ApiResponse<Boolean> logout(@RequestHeader("Authorization") String bearer){
        if (Optional.ofNullable(bearer) == null || !bearer.startsWith("Bearer "))
                throw new InvalidTokenException("Token is not valid");

        String token = bearer.substring(7);
        jwtService.getJwtUser(token);

        Object cachedToken = redisTemplate.opsForValue().get(token);
        if (cachedToken == null){
            redisTemplate.opsForValue().set(token, token, 24, TimeUnit.HOURS);
        }
        
        return new ApiResponse<>(Status.SUCCESS, true, "User logged out successfully");
    }
}
