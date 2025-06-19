package com.rental.serviceimpl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.rental.dto.DeliveryDTO;
import com.rental.entity.Delivery;
import com.rental.entity.Driver;
import com.rental.repository.DeliveryRepository;
import com.rental.repository.DriverRepository;
import com.rental.service.DeliveryService;

@Service
public class DeliveryServiceImpl implements DeliveryService {

    @Autowired
    DeliveryRepository deliveryRepository;

    @Autowired
    DriverRepository driverRepository;

    @Override
    public void createDelivery(DeliveryDTO dto) {
        Driver driver = driverRepository.findById(dto.getDriverId())
                .orElseThrow(() -> new RuntimeException("Driver not found"));

        Delivery delivery = new Delivery();
        delivery.setDriver(driver);
        delivery.setDeliveryDate(dto.getDeliveryDate());
        delivery.setStatus(dto.getStatus());

        deliveryRepository.save(delivery);
    }
}
