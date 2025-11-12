package com.rental.serviceimpl;

import com.rental.dto.ReferralConfigDto;
import com.rental.entity.ReferralConfig;
import com.rental.repository.ReferralConfigRepository;
import com.rental.service.ReferralConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReferralConfigServiceImpl implements ReferralConfigService {
	
    @Autowired
    private ReferralConfigRepository referralConfigRepository;
    
    private static final Logger log=LoggerFactory.getLogger(ReferralConfigServiceImpl.class);
    

    @Override
    public ReferralConfig getCurrentConfig() {
        ReferralConfig config = referralConfigRepository.findAll()
                .stream()
                .findFirst()
                .orElse(null);

        if (config == null) {
            log.warn("Referral configuration not found, returning default values.");
            config = new ReferralConfig();
            config.setReferralDiscountAmount(0.0);
            config.setCouponExpiryDays(0);
            config.setActive(false);

            referralConfigRepository.save(config);
        }
        return config;
    }

    @Override
    public ReferralConfig updateReferralConfig(ReferralConfigDto dto) {
        ReferralConfig config = getCurrentConfig();

        config.setReferralDiscountAmount(dto.getReferralDiscount());
        config.setCouponExpiryDays(dto.getCouponExpiryDays());
        config.setActive(dto.isActive());

        ReferralConfig savedConfig = referralConfigRepository.save(config);
        log.info("Referral config updated, returning saved config: {}", savedConfig);
        return savedConfig;
    }
}
