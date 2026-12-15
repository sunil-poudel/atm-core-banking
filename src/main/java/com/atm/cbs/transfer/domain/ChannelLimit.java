package com.atm.cbs.transfer.domain;

import com.atm.cbs.product.domain.Product;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "channel_limit")
public class ChannelLimit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "channel", nullable = false, length = 32)
    private String channel;

    @Column(name = "max_single_transaction_amount", nullable = false)
    private Long maxSingleTransactionAmount;

    @Column(name = "daily_cumulative_limit", nullable = false)
    private Long dailyCumulativeLimit;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public ChannelLimit() {}

    public ChannelLimit(Product product, String channel, Long maxSingleTransactionAmount, Long dailyCumulativeLimit) {
        this.product = product;
        this.channel = channel;
        this.maxSingleTransactionAmount = maxSingleTransactionAmount;
        this.dailyCumulativeLimit = dailyCumulativeLimit;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public Long getMaxSingleTransactionAmount() {
        return maxSingleTransactionAmount;
    }

    public void setMaxSingleTransactionAmount(Long maxSingleTransactionAmount) {
        this.maxSingleTransactionAmount = maxSingleTransactionAmount;
    }

    public Long getDailyCumulativeLimit() {
        return dailyCumulativeLimit;
    }

    public void setDailyCumulativeLimit(Long dailyCumulativeLimit) {
        this.dailyCumulativeLimit = dailyCumulativeLimit;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
