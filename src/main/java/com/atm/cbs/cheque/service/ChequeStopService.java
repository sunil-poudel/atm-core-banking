package com.atm.cbs.cheque.service;

import com.atm.cbs.cheque.domain.ChequeLeaf;
import com.atm.cbs.cheque.domain.ChequeLeafStatus;
import com.atm.cbs.cheque.repository.ChequeLeafRepository;
import com.atm.cbs.common.exception.ChequeOperationException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChequeStopService {

    private final ChequeLeafRepository leafRepository;

    public ChequeStopService(ChequeLeafRepository leafRepository) {
        this.leafRepository = leafRepository;
    }

    @Transactional
    public ChequeLeaf stopCheque(Long accountId, Long leafNumber, String reason, String stoppedBy) {
        ChequeLeaf leaf = leafRepository
                .findByAccountIdAndLeafNumber(accountId, leafNumber)
                .orElseThrow(() -> new ResourceNotFoundException("ChequeLeaf", leafNumber));

        if (leaf.getChequeStatus() == ChequeLeafStatus.CLEARED) {
            throw new ChequeOperationException("ERR_CHEQUE_ALREADY_CLEARED", "Cannot stop cheque in status CLEARED");
        }

        leaf.setChequeStatus(ChequeLeafStatus.STOPPED);
        leaf.setStopReason(reason);
        leaf.setStoppedBy(stoppedBy);
        leaf.setStoppedAt(Instant.now());

        return leafRepository.save(leaf);
    }
}
