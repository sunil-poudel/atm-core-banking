package com.atm.cbs.customer.service;

import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.domain.KycDocument;
import com.atm.cbs.customer.domain.KycStatus;
import com.atm.cbs.customer.repository.CustomerRepository;
import com.atm.cbs.customer.repository.KycDocumentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KycVerificationService {

    private final CustomerRepository customerRepository;
    private final KycDocumentRepository kycDocumentRepository;

    public KycVerificationService(CustomerRepository customerRepository, KycDocumentRepository kycDocumentRepository) {
        this.customerRepository = customerRepository;
        this.kycDocumentRepository = kycDocumentRepository;
    }

    public List<KycDocument> getCustomerDocuments(Long customerId) {
        return kycDocumentRepository.findByCustomerId(customerId);
    }

    @Transactional
    public KycDocument uploadDocument(Long customerId, String docType, String refNumber, String filePath) {
        customerRepository
                .findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));

        KycDocument doc = new KycDocument(customerId, docType, refNumber, filePath);
        return kycDocumentRepository.save(doc);
    }

    @Transactional
    public KycDocument verifyDocument(Long docId, Long verifierUserId) {
        KycDocument doc = kycDocumentRepository
                .findById(docId)
                .orElseThrow(() -> new ResourceNotFoundException("KycDocument", docId));

        doc.verify(verifierUserId);
        KycDocument saved = kycDocumentRepository.save(doc);

        // Check if all customer documents are verified
        Customer customer = customerRepository.findById(doc.getCustomerId()).orElseThrow();
        List<KycDocument> allDocs = kycDocumentRepository.findByCustomerId(customer.getId());
        boolean allVerified =
                !allDocs.isEmpty() && allDocs.stream().allMatch(d -> "VERIFIED".equals(d.getVerificationStatus()));
        if (allVerified) {
            customer.setKycStatus(KycStatus.VERIFIED);
            customerRepository.save(customer);
        }

        return saved;
    }
}
