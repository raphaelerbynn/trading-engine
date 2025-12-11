package org.example.controllers;

import java.util.List;

import org.example.dtos.ReadUserDTO;
import org.example.dtos.UserLoginResponseDTO;
import org.example.dtos.WriteUserDTO;
import org.example.exceptions.UserAlreadyExistsException;
import org.example.exceptions.UserNotCreatedException;
import org.example.exceptions.UserNotFoundException;
import org.example.models.enums.Status;
import org.example.services.UserService;
import org.example.utils.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {
    @Autowired
    private UserService userService;

    @PostMapping
    public ResponseEntity<ApiResponse<List<ReadUserDTO>>> createUser(@RequestBody WriteUserDTO user)
            throws UserNotFoundException, UserNotCreatedException, UserAlreadyExistsException {
        List<ReadUserDTO> newUser;
        ApiResponse<List<ReadUserDTO>> response;
        try {
            newUser = userService.createUser(user);
            response = new ApiResponse<>(Status.SUCCESS, newUser, "User was retrieved");

            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            response = new ApiResponse<>(Status.ERROR, List.of(), "Enter all user details");
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    @GetMapping("/id/{id}")
    public ResponseEntity<ApiResponse<List<ReadUserDTO>>> getUserByID(@PathVariable("id") String id)
            throws UserNotFoundException {
        List<ReadUserDTO> user = userService.getUserById(id);
        ApiResponse<List<ReadUserDTO>> response = new ApiResponse<>(Status.SUCCESS, user, "User was retrieved");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<ApiResponse<List<ReadUserDTO>>> getUserByEmail(@PathVariable("email") String email)
            throws UserNotFoundException {
        List<ReadUserDTO> user = userService.getUserByEmail(email);
        ApiResponse<List<ReadUserDTO>> response = new ApiResponse<>(Status.SUCCESS, user, "User was retrieved");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<UserLoginResponseDTO>> checkUserCredentials(
            @RequestParam(name = "email") String email)
            throws UserNotFoundException {

        UserLoginResponseDTO result = userService.checkPassword(email);
        ApiResponse<UserLoginResponseDTO> response = new ApiResponse<>(Status.SUCCESS, result,
                "User credentials are valid");
        return new ResponseEntity<>(response, HttpStatus.OK);

    }
}
