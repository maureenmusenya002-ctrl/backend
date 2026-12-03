package com.clientbusiness.repository;

import com.clientbusiness.model.ServiceOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ServiceOrderRepository extends JpaRepository<ServiceOrder, Long> {
    List<ServiceOrder> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    List<ServiceOrder> findAllByOrderByCreatedAtDesc();
    List<ServiceOrder> findAllByBookingDateAndBookingTimeAndStatusNot(String bookingDate, String bookingTime, String status);
}
