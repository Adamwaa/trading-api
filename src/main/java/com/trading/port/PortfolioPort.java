package com.trading.port;

import com.trading.domain.Portfolio;

import java.util.List;

public interface PortfolioPort {
    List<Portfolio> getUserPortfolio(String userId);
}
