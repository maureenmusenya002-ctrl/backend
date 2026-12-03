package com.clientbusiness.controller;

import com.clientbusiness.dto.*;
import com.clientbusiness.exception.ApiException;
import com.clientbusiness.model.ServiceCategory;
import com.clientbusiness.model.ServiceOrder;
import com.clientbusiness.model.User;
import com.clientbusiness.repository.ServiceCategoryRepository;
import com.clientbusiness.repository.ServiceOrderRepository;
import com.clientbusiness.repository.BookingSettingsRepository;
import com.clientbusiness.model.BookingSettings;
import com.clientbusiness.model.Offering;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.Map;
import com.clientbusiness.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Set<String> STATUSES = Set.of(
            ServiceOrder.PENDING, ServiceOrder.IN_PROGRESS, ServiceOrder.COMPLETED, ServiceOrder.CANCELLED);

    private final ServiceOrderRepository orders;
    private final ServiceCategoryRepository services;
    private final AuthService auth;
    private final BookingSettingsRepository bookingSettings;

    public OrderController(ServiceOrderRepository orders, ServiceCategoryRepository services, AuthService auth, BookingSettingsRepository bookingSettings) {
        this.orders = orders;
        this.services = services;
        this.auth = auth;
        this.bookingSettings = bookingSettings;
    }

    /** Customer places an order (login required). */
    @PostMapping
    public ResponseEntity<OrderDto> place(@Valid @RequestBody OrderRequest req,
                                          @RequestHeader(value = "Authorization", required = false) String header) {
        User u = auth.requireUser(header);
        ServiceCategory svc = services.findBySlug(req.serviceSlug())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That service is no longer available."));

        BookingSettings cfg = bookingSettings.findById(1L).orElseGet(() -> bookingSettings.save(new BookingSettings()));
        try {
            LocalDate date = LocalDate.parse(req.bookingDate());
            LocalTime time = LocalTime.parse(req.bookingTime());
            DayOfWeek day = date.getDayOfWeek();
            if (!cfg.getAvailableDays().contains(day.name())) throw new ApiException(HttpStatus.BAD_REQUEST, "That day is not available for bookings.");
            if (cfg.getBlockedDates() != null && java.util.Arrays.asList(cfg.getBlockedDates().split(",")).contains(date.toString())) throw new ApiException(HttpStatus.BAD_REQUEST, "That date is blocked by the admin.");
            LocalTime open = LocalTime.parse(cfg.getOpeningTime()); LocalTime close = LocalTime.parse(cfg.getClosingTime());
            if (date.isBefore(LocalDate.now()) || time.isBefore(open) || !time.isBefore(close) || ((time.toSecondOfDay()-open.toSecondOfDay())/60) % Math.max(1,cfg.getSlotMinutes()) != 0) throw new ApiException(HttpStatus.BAD_REQUEST, "That time is outside booking hours or not an allowed slot.");
        } catch (ApiException e) { throw e; } catch (Exception e) { throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid booking date or time."); }
        if (!req.paymentMethod().equalsIgnoreCase(cfg.getPaymentType())) throw new ApiException(HttpStatus.BAD_REQUEST, "Payment method is no longer available. Refresh and try again.");
        if (!orders.findAllByBookingDateAndBookingTimeAndStatusNot(req.bookingDate(),req.bookingTime(),ServiceOrder.CANCELLED).isEmpty()) throw new ApiException(HttpStatus.CONFLICT,"That appointment slot has already been booked. Please choose another time.");
        Offering chosen = svc.getOfferings().stream().filter(x -> x.getTitle().equals(req.itemTitle())).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Selected service item is invalid."));
        ServiceOrder o = new ServiceOrder();
        o.setUserId(u.getId());
        o.setCustomerName(u.getFullName());
        o.setCustomerEmail(u.getEmail());
        o.setCustomerPhone(u.getPhone());
        o.setServiceSlug(svc.getSlug());
        o.setServiceName(svc.getName());
        o.setItemTitle(req.itemTitle().trim());
        o.setQuantity(req.quantity());
        o.setUnitPrice(chosen.getPrice());
        o.setTotalPrice(chosen.getPrice() * req.quantity());
        o.setBookingDate(req.bookingDate());
        o.setBookingTime(req.bookingTime());
        o.setPaymentMethod(req.paymentMethod());
        o.setNotes(req.notes() == null ? null : req.notes().trim());
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderDto.from(orders.save(o)));
    }


    @PutMapping("/{id}/transaction")
    public OrderDto submitTransaction(@PathVariable Long id, @RequestBody Map<String,String> body,
            @RequestHeader(value="Authorization",required=false) String header) {
        User u=auth.requireUser(header);
        ServiceOrder o=orders.findById(id).filter(x->x.getUserId().equals(u.getId()))
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Order not found."));
        String code=body.getOrDefault("transactionCode","").trim();
        if(code.length()<5 || code.length()>50) throw new ApiException(HttpStatus.BAD_REQUEST,"Enter a valid transaction code.");
        o.setTransactionCode(code); o.setPaymentStatus("SUBMITTED");
        return OrderDto.from(orders.save(o));
    }

    @PutMapping("/{id}/payment-status")
    public OrderDto updatePaymentStatus(@PathVariable Long id, @RequestBody Map<String,String> body,
            @RequestHeader(value="Authorization",required=false) String header) {
        auth.requireAdmin(header);
        ServiceOrder o=orders.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Order not found."));
        String status=body.getOrDefault("paymentStatus","").toUpperCase();
        if(!Set.of("UNPAID","SUBMITTED","PAID","REJECTED").contains(status)) throw new ApiException(HttpStatus.BAD_REQUEST,"Invalid payment status.");
        o.setPaymentStatus(status); return OrderDto.from(orders.save(o));
    }

    /** The logged-in customer's own orders. */
    @GetMapping("/mine")
    public List<OrderDto> mine(@RequestHeader(value = "Authorization", required = false) String header) {
        User u = auth.requireUser(header);
        return orders.findAllByUserIdOrderByCreatedAtDesc(u.getId()).stream().map(OrderDto::from).toList();
    }

    /** Customer cancels their own order while it is still pending. */
    @PutMapping("/{id}/cancel")
    public OrderDto cancel(@PathVariable Long id,
                           @RequestHeader(value = "Authorization", required = false) String header) {
        User u = auth.requireUser(header);
        ServiceOrder o = orders.findById(id)
                .filter(x -> x.getUserId().equals(u.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found."));
        if (!ServiceOrder.PENDING.equals(o.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Only pending orders can be cancelled.");
        }
        o.setStatus(ServiceOrder.CANCELLED);
        return OrderDto.from(orders.save(o));
    }

    /** Admin: every order. */
    @GetMapping
    public List<OrderDto> all(@RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireAdmin(header);
        return orders.findAllByOrderByCreatedAtDesc().stream().map(OrderDto::from).toList();
    }

    /** Admin: change an order's status. */
    @PutMapping("/{id}/status")
    public OrderDto updateStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest req,
                                 @RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireAdmin(header);
        String status = req.status().trim().toUpperCase();
        if (!STATUSES.contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status.");
        }
        ServiceOrder o = orders.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found."));
        if (ServiceOrder.COMPLETED.equals(status) && !"PAID".equals(o.getPaymentStatus())) throw new ApiException(HttpStatus.CONFLICT, "Mark payment as PAID before completing the order.");
        o.setStatus(status);
        return OrderDto.from(orders.save(o));
    }
}
