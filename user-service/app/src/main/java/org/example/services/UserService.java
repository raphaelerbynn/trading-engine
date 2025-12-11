package org.example.services;

import java.util.List;

import org.example.dtos.ReadUserDTO;
import org.example.dtos.UserLoginResponseDTO;
import org.example.dtos.WriteUserDTO;
import org.example.exceptions.UserAlreadyExistsException;
import org.example.exceptions.UserNotCreatedException;
import org.example.exceptions.UserNotFoundException;
import org.example.models.User;
import org.example.models.enums.Role;
import org.example.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    @Autowired
    private UserRepository userRepository;

    public List<ReadUserDTO> getUserByEmail(String email) throws UserNotFoundException {
        List<ReadUserDTO> user = this.userRepository.findByEmail(email);
        if (user.isEmpty())
            throw new UserNotFoundException("User does not exist");
        return user;
    }

    public List<ReadUserDTO> getUserById(String id) throws UserNotFoundException {
        List<ReadUserDTO> user = this.userRepository.findById(id);
        if (user.isEmpty())
            throw new UserNotFoundException("User do not exist");
        return user;
    }

    public List<ReadUserDTO> createUser(WriteUserDTO dto)
            throws UserAlreadyExistsException, UserNotCreatedException {

        if (!userRepository.findByEmail(dto.email()).isEmpty()) {
            throw new UserAlreadyExistsException("Email already registered");
        }

        Role role = Role.CUSTOMER;

        User user = new User(dto.fullname(), dto.email(), dto.password(), role);

        boolean saved = userRepository.save(user);
        if (!saved) {
            throw new UserNotCreatedException("Failed to create user");
        }

        return List.of(new ReadUserDTO(
                user.getId(),
                user.getFullname(),
                user.getEmail(),
                user.getRole()));
    }

    public UserLoginResponseDTO checkPassword(String email)
            throws UserNotFoundException {
        UserLoginResponseDTO result = userRepository.checkPassword(email);
        return result;
    }
}
