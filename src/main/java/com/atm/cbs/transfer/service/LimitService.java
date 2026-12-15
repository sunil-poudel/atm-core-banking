package com.atm.cbs.transfer.service;

import com.atm.cbs.common.exception.LimitExceededException;
import com.atm.cbs.transfer.domain.ChannelLimit;
import com.atm.cbs.transfer.repository.ChannelLimitRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class LimitService {

    private final ChannelLimitRepository channelLimitRepository;

    public LimitService(ChannelLimitRepository channelLimitRepository) {
        this.channelLimitRepository = channelLimitRepository;
    }

    public void validateLimit(Long productId, String channel, Long requestedAmount, Long currentDailyTotal) {
        Optional<ChannelLimit> limitOpt = channelLimitRepository.findByProductIdAndChannel(productId, channel);
        if (limitOpt.isEmpty()) {
            return;
        }

        ChannelLimit limit = limitOpt.get();
        if (requestedAmount > limit.getMaxSingleTransactionAmount()) {
            throw new LimitExceededException(channel, requestedAmount, limit.getMaxSingleTransactionAmount());
        }

        long newDailyTotal = currentDailyTotal + requestedAmount;
        if (newDailyTotal > limit.getDailyCumulativeLimit()) {
            throw new LimitExceededException(channel, newDailyTotal, limit.getDailyCumulativeLimit());
        }
    }
}
