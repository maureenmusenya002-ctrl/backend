package com.clientbusiness.repository;
import com.clientbusiness.model.OrderDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface OrderDocumentRepository extends JpaRepository<OrderDocument,Long> {
    List<OrderDocument> findAllByOrderIdOrderByIdAsc(Long orderId);
    Optional<OrderDocument> findByIdAndOrderId(Long id, Long orderId);
}
