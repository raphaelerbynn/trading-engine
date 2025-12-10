package org.example.services;

import java.time.LocalDateTime;
import java.util.List;

import org.example.dtos.ReadPortfolioDTO;
import org.example.dtos.UpdatePortfolioDTO;
import org.example.dtos.WritePortfolioDTO;
import org.example.exceptions.PortfolioNotCreatedException;
import org.example.exceptions.PortfolioNotDeletedException;
import org.example.exceptions.PortfolioNotFoundException;
import org.example.exceptions.PortfolioNotUpdatedException;
import org.example.exceptions.UserNotFoundException;
import org.example.models.Portfolio;
import org.example.repositories.PortfolioRepository;
import org.example.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PortfolioService {
    @Autowired
    private PortfolioRepository portfolioRepository;

    @Autowired
    private UserRepository userRepository;

    public List<ReadPortfolioDTO> getAllPortfolios() {
        return portfolioRepository.findAll();
    }

    public ReadPortfolioDTO getPortfolioById(String id) throws PortfolioNotFoundException {
        List<ReadPortfolioDTO> portfolios = portfolioRepository.findById(id);
        if (portfolios.isEmpty())
            throw new PortfolioNotFoundException("Portfolio does not exist");
        return portfolios.get(0);
    }

    public List<ReadPortfolioDTO> getPortfoliosByUserId(String userId) throws PortfolioNotFoundException {
        List<ReadPortfolioDTO> portfolios = portfolioRepository.findByUserId(userId);
        if (portfolios.isEmpty())
            throw new PortfolioNotFoundException("No portfolios found for this user");
        return portfolios;
    }

    public ReadPortfolioDTO createPortfolio(WritePortfolioDTO dto)
            throws PortfolioNotCreatedException, UserNotFoundException {
        // Verify user exists
        if (userRepository.findById(dto.userId()).isEmpty())
            throw new UserNotFoundException("User does not exist");

        try {
            Portfolio portfolio = new Portfolio(dto.userId(), dto.name());
            portfolio.setCreatedAt(LocalDateTime.now());
            portfolio.setUpdatedAt(portfolio.getCreatedAt());

            portfolioRepository.save(portfolio);

            return new ReadPortfolioDTO(
                    portfolio.getId(),
                    portfolio.getUserId(),
                    portfolio.getName(),
                    portfolio.getCreatedAt(),
                    portfolio.getUpdatedAt());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid argument: " + e.getMessage());
        }
    }

    public ReadPortfolioDTO updatePortfolio(String id, UpdatePortfolioDTO dto)
            throws PortfolioNotFoundException, PortfolioNotUpdatedException {
        List<ReadPortfolioDTO> existing = portfolioRepository.findById(id);
        if (existing.isEmpty())
            throw new PortfolioNotFoundException("Portfolio does not exist");

        portfolioRepository.update(id, dto.name());

        return getPortfolioById(id);
    }

    public boolean deletePortfolio(String id)
            throws PortfolioNotFoundException, PortfolioNotDeletedException {
        List<ReadPortfolioDTO> existing = portfolioRepository.findById(id);
        if (existing.isEmpty())
            throw new PortfolioNotFoundException("Portfolio does not exist");

        return portfolioRepository.softDelete(id);
    }
}
