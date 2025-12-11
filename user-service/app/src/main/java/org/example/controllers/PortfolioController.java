package org.example.controllers;

import java.util.List;

import org.example.dtos.ReadPortfolioDTO;
import org.example.dtos.UpdatePortfolioDTO;
import org.example.dtos.WritePortfolioDTO;
import org.example.exceptions.PortfolioNotCreatedException;
import org.example.exceptions.PortfolioNotDeletedException;
import org.example.exceptions.PortfolioNotFoundException;
import org.example.exceptions.PortfolioNotUpdatedException;
import org.example.exceptions.UserNotFoundException;
import org.example.models.enums.Status;
import org.example.services.PortfolioService;
import org.example.utils.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/portfolios")
public class PortfolioController {
    @Autowired
    private PortfolioService portfolioService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ReadPortfolioDTO>>> getAllPortfolios() {
        List<ReadPortfolioDTO> portfolios = portfolioService.getAllPortfolios();
        ApiResponse<List<ReadPortfolioDTO>> response = new ApiResponse<>(
                Status.SUCCESS, portfolios, "Portfolios retrieved successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReadPortfolioDTO>> getPortfolioById(
            @PathVariable("id") String id) throws PortfolioNotFoundException {
        ReadPortfolioDTO portfolio = portfolioService.getPortfolioById(id);
        ApiResponse<ReadPortfolioDTO> response = new ApiResponse<>(
                Status.SUCCESS, portfolio, "Portfolio retrieved successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<ReadPortfolioDTO>>> getPortfoliosByUserId(
            @PathVariable("userId") String userId) throws PortfolioNotFoundException {
        List<ReadPortfolioDTO> portfolios = portfolioService.getPortfoliosByUserId(userId);
        ApiResponse<List<ReadPortfolioDTO>> response = new ApiResponse<>(
                Status.SUCCESS, portfolios, "User portfolios retrieved successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReadPortfolioDTO>> createPortfolio(
            @RequestBody WritePortfolioDTO dto)
            throws PortfolioNotCreatedException, UserNotFoundException {
        try {
            ReadPortfolioDTO portfolio = portfolioService.createPortfolio(dto);
            ApiResponse<ReadPortfolioDTO> response = new ApiResponse<>(
                    Status.SUCCESS, portfolio, "Portfolio created successfully");
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            ApiResponse<ReadPortfolioDTO> response = new ApiResponse<>(
                    Status.ERROR, null, "Invalid portfolio data: " + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ReadPortfolioDTO>> updatePortfolio(
            @PathVariable("id") String id,
            @RequestBody UpdatePortfolioDTO dto)
            throws PortfolioNotFoundException, PortfolioNotUpdatedException {
        ReadPortfolioDTO portfolio = portfolioService.updatePortfolio(id, dto);
        ApiResponse<ReadPortfolioDTO> response = new ApiResponse<>(
                Status.SUCCESS, portfolio, "Portfolio updated successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Boolean>> deletePortfolio(
            @PathVariable("id") String id)
            throws PortfolioNotFoundException, PortfolioNotDeletedException {
        boolean deleted = portfolioService.deletePortfolio(id);
        ApiResponse<Boolean> response = new ApiResponse<>(
                Status.SUCCESS, deleted, "Portfolio deleted successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
