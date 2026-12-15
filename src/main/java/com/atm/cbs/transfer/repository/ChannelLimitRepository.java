package com.atm.cbs.transfer.repository;

import com.atm.cbs.transfer.domain.ChannelLimit;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChannelLimitRepository extends JpaRepository<ChannelLimit, Long> {
    Optional<ChannelLimit> findByProductIdAndChannel(Long productId, String channel);
}
