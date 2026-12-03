package com.clientbusiness.dto;

import com.clientbusiness.model.ServiceOrder;
import java.time.Instant;

public record OrderDto(Long id, String serviceSlug, String serviceName, String itemTitle, int quantity,
                       String notes, String status, Instant createdAt,
                       String customerName, String customerEmail, String customerPhone,
                       double unitPrice, double totalPrice, String bookingDate, String bookingTime, String paymentMethod, String transactionCode, String paymentStatus) {
    public static OrderDto from(ServiceOrder o) {
        return new OrderDto(o.getId(), o.getServiceSlug(), o.getServiceName(), o.getItemTitle(), o.getQuantity(),
                o.getNotes(), o.getStatus(), o.getCreatedAt(),
                o.getCustomerName(), o.getCustomerEmail(), o.getCustomerPhone(),
                o.getUnitPrice(), o.getTotalPrice(), o.getBookingDate(), o.getBookingTime(), o.getPaymentMethod(), o.getTransactionCode(), o.getPaymentStatus());
    }
}
