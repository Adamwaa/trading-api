package com.trading.api;

import com.trading.domain.Asset;
import com.trading.port.AssetPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AssetController {

    private final AssetPort assetPort;

    public AssetController(AssetPort assetPort) {
        this.assetPort = assetPort;
    }

    @GetMapping("/assets")
    public List<Asset> getAssets() {
        return assetPort.getAvailableAssets();
    }
}
