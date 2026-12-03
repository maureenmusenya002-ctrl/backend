package com.clientbusiness.model;

import jakarta.persistence.*;

@Entity
@Table(name="booking_settings")
public class BookingSettings {
 @Id private Long id=1L;
 @Column(length=100) private String availableDays="MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY";
 private String openingTime="09:00";
 private String closingTime="17:00";
 private int slotMinutes=30;
 @Column(length=4000) private String blockedDates="";
 private String paymentType="TILL";
 private String tillNumber="";
 private String paybillNumber="";
 private String accountNumber="";
 private String pochiNumber="";
 private String paymentName="";
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public String getAvailableDays(){return availableDays;} public void setAvailableDays(String v){availableDays=v;}
 public String getOpeningTime(){return openingTime;} public void setOpeningTime(String v){openingTime=v;}
 public String getClosingTime(){return closingTime;} public void setClosingTime(String v){closingTime=v;}
 public int getSlotMinutes(){return slotMinutes;} public void setSlotMinutes(int v){slotMinutes=v;}
 public String getBlockedDates(){return blockedDates;} public void setBlockedDates(String v){blockedDates=v;}
 public String getPaymentType(){return paymentType;} public void setPaymentType(String v){paymentType=v;}
 public String getTillNumber(){return tillNumber;} public void setTillNumber(String v){tillNumber=v;}
 public String getPaybillNumber(){return paybillNumber;} public void setPaybillNumber(String v){paybillNumber=v;}
 public String getAccountNumber(){return accountNumber;} public void setAccountNumber(String v){accountNumber=v;}
 public String getPochiNumber(){return pochiNumber;} public void setPochiNumber(String v){pochiNumber=v;}
 public String getPaymentName(){return paymentName;} public void setPaymentName(String v){paymentName=v;}
}
