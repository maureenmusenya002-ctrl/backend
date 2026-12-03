package com.clientbusiness.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "order_documents")
public class OrderDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false) private Long orderId;
    @Column(nullable=false, length=255) private String originalFilename;
    @Column(nullable=false, length=255) private String storedFilename;
    @Column(nullable=false, length=120) private String contentType;
    @Column(nullable=false) private long sizeBytes;
    @Column(nullable=false) private Instant uploadedAt = Instant.now();
    public Long getId(){return id;}
    public Long getOrderId(){return orderId;} public void setOrderId(Long v){orderId=v;}
    public String getOriginalFilename(){return originalFilename;} public void setOriginalFilename(String v){originalFilename=v;}
    public String getStoredFilename(){return storedFilename;} public void setStoredFilename(String v){storedFilename=v;}
    public String getContentType(){return contentType;} public void setContentType(String v){contentType=v;}
    public long getSizeBytes(){return sizeBytes;} public void setSizeBytes(long v){sizeBytes=v;}
    public Instant getUploadedAt(){return uploadedAt;}
}
