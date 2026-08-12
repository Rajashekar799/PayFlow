package com.payflow.gateway;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/gateway/payments")
public class GatewayController {

    private final GatewayService gatewayService;

    public GatewayController(GatewayService gatewayService) {
        this.gatewayService = gatewayService;
    }

    @PostMapping
    public GatewayDtos.InitiateResponse initiate(@Valid @RequestBody GatewayDtos.InitiateRequest request) {
        return gatewayService.initiate(request);
    }

    @PostMapping("/{gatewayTransactionId}/simulate")
    public GatewayDtos.SimulateResponse simulate(@PathVariable String gatewayTransactionId,
                                                 @RequestBody GatewayDtos.SimulateRequest request) {
        return gatewayService.simulate(gatewayTransactionId, request);
    }
}
