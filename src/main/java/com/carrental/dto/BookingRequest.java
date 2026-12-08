package com.carrental.dto;
import jakarta.validation.constraints.*; import java.time.LocalDate; import com.carrental.model.PaymentMethod;
public record BookingRequest(@NotNull Long carId,@NotNull LocalDate fromDate,@NotNull LocalDate toDate,@NotNull PaymentMethod paymentMethod){}
