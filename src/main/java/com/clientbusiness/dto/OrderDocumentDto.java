package com.clientbusiness.dto;
import com.clientbusiness.model.OrderDocument;
import java.time.Instant;
public record OrderDocumentDto(Long id, String originalFilename, String contentType, long sizeBytes, Instant uploadedAt) {
 public static OrderDocumentDto from(OrderDocument d){return new OrderDocumentDto(d.getId(),d.getOriginalFilename(),d.getContentType(),d.getSizeBytes(),d.getUploadedAt());}
}
