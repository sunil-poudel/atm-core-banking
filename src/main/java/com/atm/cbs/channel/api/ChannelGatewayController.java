package com.atm.cbs.channel.api;

import com.atm.cbs.channel.service.ChannelGatewayService;
import com.atm.cbs.common.time.BusinessDateProvider;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/channel")
public class ChannelGatewayController {

    private final ChannelGatewayService gatewayService;
    private final BusinessDateProvider businessDateProvider;

    public record BalanceInquiryRequest(String terminalId, String accountNumber) {}

    public record ChannelDebitRequest(String terminalId, String accountNumber, Long amount, String currency) {}

    public record ChannelReversalRequest(
            String terminalId, String originalAuthorizationCode, String accountNumber, Long amount, String reason) {}

    public ChannelGatewayController(ChannelGatewayService gatewayService, BusinessDateProvider businessDateProvider) {
        this.gatewayService = gatewayService;
        this.businessDateProvider = businessDateProvider;
    }

    @PostMapping("/balance-inquiry")
    public ResponseEntity<ChannelGatewayService.BalanceInquiryResponse> balanceInquiry(
            @RequestBody BalanceInquiryRequest request) {
        return ResponseEntity.ok(gatewayService.inquireBalance(request.terminalId(), request.accountNumber()));
    }

    @PostMapping("/debit")
    public ResponseEntity<ChannelGatewayService.ChannelDebitResponse> debit(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody ChannelDebitRequest request) {
        LocalDate date = businessDateProvider.getBusinessDate();
        ChannelGatewayService.ChannelDebitResponse response = gatewayService.debit(
                idempotencyKey,
                request.terminalId(),
                request.accountNumber(),
                request.amount(),
                request.currency(),
                date);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reversal")
    public ResponseEntity<ChannelGatewayService.ChannelReversalResponse> reversal(
            @RequestBody ChannelReversalRequest request) {
        LocalDate date = businessDateProvider.getBusinessDate();
        ChannelGatewayService.ChannelReversalResponse response = gatewayService.reverse(
                request.terminalId(),
                request.originalAuthorizationCode(),
                request.accountNumber(),
                request.amount(),
                request.reason(),
                date);
        return ResponseEntity.ok(response);
    }
}
