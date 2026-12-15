package com.atm.cbs.transfer.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.atm.cbs.common.exception.LimitExceededException;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.transfer.domain.ChannelLimit;
import com.atm.cbs.transfer.repository.ChannelLimitRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LimitServiceTest {

    @Mock
    private ChannelLimitRepository channelLimitRepository;

    private LimitService limitService;

    @BeforeEach
    void setUp() {
        limitService = new LimitService(channelLimitRepository);
    }

    @Test
    @DisplayName("Should pass when amount is within single and daily limits")
    void testLimitWithinBounds() {
        Product product = new Product();
        product.setId(1L);

        ChannelLimit limit =
                new ChannelLimit(product, "INTERNET_BANKING", 500000L, 2000000L); // Max single $5,000, daily $20,000
        when(channelLimitRepository.findByProductIdAndChannel(1L, "INTERNET_BANKING"))
                .thenReturn(Optional.of(limit));

        assertThatCode(() -> limitService.validateLimit(1L, "INTERNET_BANKING", 300000L, 1000000L))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Should reject when single transaction exceeds max limit")
    void testExceedsSingleTransactionLimit() {
        Product product = new Product();
        product.setId(1L);

        ChannelLimit limit = new ChannelLimit(product, "INTERNET_BANKING", 500000L, 2000000L);
        when(channelLimitRepository.findByProductIdAndChannel(1L, "INTERNET_BANKING"))
                .thenReturn(Optional.of(limit));

        assertThatThrownBy(() -> limitService.validateLimit(1L, "INTERNET_BANKING", 600000L, 0L))
                .isInstanceOf(LimitExceededException.class)
                .hasMessageContaining("exceeds allowed limit of 500000");
    }

    @Test
    @DisplayName("Should reject when daily cumulative total exceeds limit")
    void testExceedsDailyCumulativeLimit() {
        Product product = new Product();
        product.setId(1L);

        ChannelLimit limit = new ChannelLimit(product, "INTERNET_BANKING", 500000L, 2000000L);
        when(channelLimitRepository.findByProductIdAndChannel(1L, "INTERNET_BANKING"))
                .thenReturn(Optional.of(limit));

        assertThatThrownBy(() -> limitService.validateLimit(1L, "INTERNET_BANKING", 300000L, 1800000L))
                .isInstanceOf(LimitExceededException.class)
                .hasMessageContaining("exceeds allowed limit of 2000000");
    }
}
