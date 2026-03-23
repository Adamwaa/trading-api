package com.trading.api;

import com.trading.domain.Portfolio;
import com.trading.port.PortfolioPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PortfolioController {

    private final PortfolioPort portfolioPort;

    public PortfolioController(PortfolioPort portfolioPort) {
        this.portfolioPort = portfolioPort;
    }

    @GetMapping("/portfolio/{userId}")
    public List<Portfolio> getUserPortfolio(@PathVariable String userId) {
        return portfolioPort.getUserPortfolio(userId);
    }
}
