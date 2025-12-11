package org.example.services;

import java.time.LocalDateTime;
import java.util.List;

import org.example.dtos.ReadHoldingDTO;
import org.example.dtos.UpdateHoldingDTO;
import org.example.dtos.WriteHoldingDTO;
import org.example.exceptions.HoldingNotCreatedException;
import org.example.exceptions.HoldingNotDeletedException;
import org.example.exceptions.HoldingNotFoundException;
import org.example.exceptions.HoldingNotUpdatedException;
import org.example.exceptions.PortfolioNotFoundException;
import org.example.models.Holding;
import org.example.repositories.HoldingRepository;
import org.example.repositories.PortfolioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class HoldingService {
    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private PortfolioRepository portfolioRepository;

    public List<ReadHoldingDTO> getAllHoldings() {
        return holdingRepository.findAll();
    }

    public ReadHoldingDTO getHoldingById(String id) throws HoldingNotFoundException {
        List<ReadHoldingDTO> holdings = holdingRepository.findById(id);
        if (holdings.isEmpty())
            throw new HoldingNotFoundException("Holding does not exist");
        return holdings.get(0);
    }

    public List<ReadHoldingDTO> getHoldingsByPortfolioId(String portfolioId)
            throws HoldingNotFoundException {
        List<ReadHoldingDTO> holdings = holdingRepository.findByPortfolioId(portfolioId);
        if (holdings.isEmpty())
            throw new HoldingNotFoundException("No holdings found for this portfolio");
        return holdings;
    }

    public List<ReadHoldingDTO> getHoldingsByTicker(String ticker)
            throws HoldingNotFoundException {
        List<ReadHoldingDTO> holdings = holdingRepository.findByTicker(ticker);
        if (holdings.isEmpty())
            throw new HoldingNotFoundException("No holdings found for this ticker");
        return holdings;
    }

    public ReadHoldingDTO createHolding(WriteHoldingDTO dto)
            throws HoldingNotCreatedException, PortfolioNotFoundException {
        if (portfolioRepository.findById(dto.portfolioId()).isEmpty())
            throw new PortfolioNotFoundException("Portfolio does not exist");

        if (dto.quantity() < 0)
            throw new IllegalArgumentException("Quantity cannot be negative");

        try {
            Holding holding = new Holding(
                    dto.portfolioId(),
                    dto.ticker(),
                    dto.quantity(),
                    dto.avgBuyPrice());
            holding.setCreatedAt(LocalDateTime.now());
            holding.setUpdatedAt(holding.getCreatedAt());

            holdingRepository.save(holding);

            return new ReadHoldingDTO(
                    holding.getId(),
                    holding.getPortfolioId(),
                    holding.getTicker(),
                    holding.getQuantity(),
                    holding.getAvgBuyPrice(),
                    holding.getCreatedAt(),
                    holding.getUpdatedAt());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid argument: " + e.getMessage());
        }
    }

    public ReadHoldingDTO updateHolding(String id, UpdateHoldingDTO dto)
            throws HoldingNotFoundException, HoldingNotUpdatedException {
        List<ReadHoldingDTO> existing = holdingRepository.findById(id);
        if (existing.isEmpty())
            throw new HoldingNotFoundException("Holding does not exist");

        if (dto.quantity() < 0)
            throw new IllegalArgumentException("Quantity cannot be negative");

        holdingRepository.update(id, dto.quantity(), dto.avgBuyPrice());

        return getHoldingById(id);
    }

    public boolean deleteHolding(String id)
            throws HoldingNotFoundException, HoldingNotDeletedException {
        List<ReadHoldingDTO> existing = holdingRepository.findById(id);
        if (existing.isEmpty())
            throw new HoldingNotFoundException("Holding does not exist");

        return holdingRepository.softDelete(id);
    }
}
