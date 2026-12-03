package com.clientbusiness.model;

import jakarta.persistence.*;
import java.time.Instant;

/** An order a logged-in customer places for a service (e.g. "Binding - Spiral Binding x 3"). */
@Entity
@Table(name = "service_orders")
public class ServiceOrder {

    public static final String PENDING = "PENDING";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;
    private String customerName;
    private String customerEmail;
    private String customerPhone;

    @Column(nullable = false)
    private String serviceSlug;
    private String serviceName;
    private String itemTitle;

    private int quantity = 1;
    private double unitPrice;
    private double totalPrice;
    private String bookingDate;
    private String bookingTime;
    private String paymentMethod;
    private String transactionCode;
    @Column(nullable=false) private String paymentStatus="UNPAID";

    @Column(length = 1000)
    private String notes;

    @Column(nullable = false, length = 20)
    private String status = PENDING;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String v) { this.customerName = v; }
    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String v) { this.customerEmail = v; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String v) { this.customerPhone = v; }
    public String getServiceSlug() { return serviceSlug; }
    public void setServiceSlug(String v) { this.serviceSlug = v; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String v) { this.serviceName = v; }
    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String v) { this.itemTitle = v; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice(){return unitPrice;} public void setUnitPrice(double v){unitPrice=v;}
    public double getTotalPrice(){return totalPrice;} public void setTotalPrice(double v){totalPrice=v;}
    public String getBookingDate(){return bookingDate;} public void setBookingDate(String v){bookingDate=v;}
    public String getBookingTime(){return bookingTime;} public void setBookingTime(String v){bookingTime=v;}
    public String getPaymentMethod(){return paymentMethod;} public void setPaymentMethod(String v){paymentMethod=v;}
    public String getTransactionCode(){return transactionCode;} public void setTransactionCode(String v){transactionCode=v;}
    public String getPaymentStatus(){return paymentStatus;} public void setPaymentStatus(String v){paymentStatus=v;}
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
}
