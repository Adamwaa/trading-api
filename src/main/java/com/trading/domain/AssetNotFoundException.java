package com.trading.domain;

import java.util.List;

public class AssetNotFoundException extends RuntimeException {
    private final List<String> symbols;

    public AssetNotFoundException(List<String> symbols) {
        super("Assets not found: " + symbols);
        this.symbols = symbols;
    }

    public List<String> getSymbols() {
        return symbols;
    }
}
