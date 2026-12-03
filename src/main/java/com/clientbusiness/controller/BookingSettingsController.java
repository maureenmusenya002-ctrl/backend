package com.clientbusiness.controller;
import com.clientbusiness.model.BookingSettings;
import com.clientbusiness.repository.BookingSettingsRepository;
import com.clientbusiness.service.AuthService;
import org.springframework.web.bind.annotation.*;
import com.clientbusiness.exception.ApiException;
import org.springframework.http.HttpStatus;
import java.time.LocalTime;
import java.util.Set;
@RestController @RequestMapping("/api/booking-settings")
public class BookingSettingsController {
 private final BookingSettingsRepository repo; private final AuthService auth;
 public BookingSettingsController(BookingSettingsRepository r,AuthService a){repo=r;auth=a;}
 @GetMapping public BookingSettings get(@RequestHeader(value="Authorization",required=false) String h){auth.requireUser(h);return repo.findById(1L).orElseGet(()->repo.save(new BookingSettings()));}
 @PutMapping public BookingSettings update(@RequestBody BookingSettings s,@RequestHeader(value="Authorization",required=false) String h){auth.requireAdmin(h);
  if(s.getAvailableDays()==null || java.util.Arrays.stream(s.getAvailableDays().split(",")).anyMatch(d->!Set.of("MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY","SUNDAY").contains(d))) throw new ApiException(HttpStatus.BAD_REQUEST,"Invalid available day settings.");
  if(s.getSlotMinutes()<5 || s.getSlotMinutes()>240) throw new ApiException(HttpStatus.BAD_REQUEST,"Booking interval must be between 5 and 240 minutes.");
  try { if(!LocalTime.parse(s.getOpeningTime()).isBefore(LocalTime.parse(s.getClosingTime()))) throw new ApiException(HttpStatus.BAD_REQUEST,"Closing time must be after opening time."); }
  catch(ApiException e){throw e;} catch(Exception e){throw new ApiException(HttpStatus.BAD_REQUEST,"Enter valid opening and closing times.");}
  if(s.getPaymentType()==null || !Set.of("TILL","PAYBILL","POCHI").contains(s.getPaymentType())) throw new ApiException(HttpStatus.BAD_REQUEST,"Choose a valid payment type.");
  s.setId(1L);return repo.save(s);}
}
