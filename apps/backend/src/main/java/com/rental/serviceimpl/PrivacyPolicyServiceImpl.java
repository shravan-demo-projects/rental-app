package com.rental.serviceimpl;

import com.rental.dto.PrivacyPolicyDTO;
import com.rental.entity.PrivacyPolicy;
import com.rental.repository.PrivacyPolicyRepository;
import com.rental.service.PrivacyPolicyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PrivacyPolicyServiceImpl implements PrivacyPolicyService {

    @Autowired
    private PrivacyPolicyRepository repo;

    @Override
    public PrivacyPolicyDTO get() {
        PrivacyPolicy policy = repo.findAll().stream().findFirst().orElse(null);
        if (policy == null) return null;
        return toDto(policy);
    }

    @Override
    public PrivacyPolicyDTO update(String content) {
        PrivacyPolicy policy = repo.findAll().stream().findFirst().orElse(null);
        if (policy == null) {
            policy = new PrivacyPolicy();
        }
        policy.setContent(content);
        PrivacyPolicy saved = repo.save(policy);
        return toDto(saved);
    }

    private PrivacyPolicyDTO toDto(PrivacyPolicy e) {
        PrivacyPolicyDTO dto = new PrivacyPolicyDTO();
        dto.setId(e.getId());
        dto.setContent(e.getContent());
        dto.setLastUpdated(e.getLastUpdated());
        return dto;
    }
}