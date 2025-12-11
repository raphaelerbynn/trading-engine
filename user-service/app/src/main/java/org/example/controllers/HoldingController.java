package org.example.controllers;

import java.util.List;

import org.example.dtos.ReadHoldingDTO;
import org.example.dtos.UpdateHoldingDTO;
import org.example.dtos.WriteHoldingDTO;
import org.example.exceptions.HoldingNotCreatedException;
import org.example.exceptions.HoldingNotDeletedException;
import org.example.exceptions.HoldingNotFoundException;
import org.example.exceptions.HoldingNotUpdatedException;
import org.example.exceptions.PortfolioNotFoundException;
import org.example.models.enums.Status;
import org.example.services.HoldingService;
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
@RequestMapping("/holdings")
public class HoldingController {
    @Autowired
    private HoldingService holdingService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ReadHoldingDTO>>> getAllHoldings() {
        List<ReadHoldingDTO> holdings = holdingService.getAllHoldings();
        ApiResponse<List<ReadHoldingDTO>> response = new ApiResponse<>(
                Status.SUCCESS, holdings, "Holdings retrieved successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ReadHoldingDTO>> getHoldingById(
            @PathVariable("id") String id) throws HoldingNotFoundException {
        ReadHoldingDTO holding = holdingService.getHoldingById(id);
        ApiResponse<ReadHoldingDTO> response = new ApiResponse<>(
                Status.SUCCESS, holding, "Holding retrieved successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/portfolio/{portfolioId}")
    public ResponseEntity<ApiResponse<List<ReadHoldingDTO>>> getHoldingsByPortfolioId(
            @PathVariable("portfolioId") String portfolioId) throws HoldingNotFoundException {
        List<ReadHoldingDTO> holdings = holdingService.getHoldingsByPortfolioId(portfolioId);
        ApiResponse<List<ReadHoldingDTO>> response = new ApiResponse<>(
                Status.SUCCESS, holdings, "Portfolio holdings retrieved successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/ticker/{ticker}")
    public ResponseEntity<ApiResponse<List<ReadHoldingDTO>>> getHoldingsByTicker(
            @PathVariable("ticker") String ticker) throws HoldingNotFoundException {
        List<ReadHoldingDTO> holdings = holdingService.getHoldingsByTicker(ticker);
        ApiResponse<List<ReadHoldingDTO>> response = new ApiResponse<>(
                Status.SUCCESS, holdings, "Ticker holdings retrieved successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReadHoldingDTO>> createHolding(
            @RequestBody WriteHoldingDTO dto)
            throws HoldingNotCreatedException, PortfolioNotFoundException {
        try {
            ReadHoldingDTO holding = holdingService.createHolding(dto);
            ApiResponse<ReadHoldingDTO> response = new ApiResponse<>(
                    Status.SUCCESS, holding, "Holding created successfully");
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            ApiResponse<ReadHoldingDTO> response = new ApiResponse<>(
                    Status.ERROR, null, "Invalid holding data: " + e.getMessage());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ReadHoldingDTO>> updateHolding(
            @PathVariable("id") String id,
            @RequestBody UpdateHoldingDTO dto)
            throws HoldingNotFoundException, HoldingNotUpdatedException {
        ReadHoldingDTO holding = holdingService.updateHolding(id, dto);
        ApiResponse<ReadHoldingDTO> response = new ApiResponse<>(
                Status.SUCCESS, holding, "Holding updated successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Boolean>> deleteHolding(
            @PathVariable("id") String id)
            throws HoldingNotFoundException, HoldingNotDeletedException {
        boolean deleted = holdingService.deleteHolding(id);
        ApiResponse<Boolean> response = new ApiResponse<>(
                Status.SUCCESS, deleted, "Holding deleted successfully");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
