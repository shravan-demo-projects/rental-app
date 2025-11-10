package com.rental.service;

import com.rental.dto.ReferralConfigDto;
import com.rental.entity.ReferralConfig;

public interface ReferralConfigService {
    ReferralConfig getCurrentConfig();
    ReferralConfig updateReferralConfig(ReferralConfigDto dto);
}
