package com.pawcare.dto;

import java.time.LocalDate;

public record DailyReport(LocalDate date, Capacity capacity, Revenue revenue) {
  public record KennelUsage(long booked, long available) {}

  public record Capacity(KennelUsage SMALL, KennelUsage LARGE) {}

  public record Revenue(int count, long totalPrice, long totalFee, long discount, long finalAmount) {}
}
