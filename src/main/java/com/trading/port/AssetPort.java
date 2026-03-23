package com.trading.port;

import com.trading.domain.Asset;

import java.util.List;
import java.util.Optional;

public interface AssetPort {
    List<Asset> getAvailableAssets();
    Optional<Asset> getAsset(String symbol);
}
