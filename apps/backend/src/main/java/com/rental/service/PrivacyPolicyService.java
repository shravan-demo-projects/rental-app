package com.rental.service;

import com.rental.dto.PrivacyPolicyDTO;

public interface PrivacyPolicyService {
    PrivacyPolicyDTO get();
    PrivacyPolicyDTO update(String content);
}