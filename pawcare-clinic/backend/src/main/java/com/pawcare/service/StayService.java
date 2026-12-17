package com.pawcare.service;

import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.DailyReport;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.exception.ApiException;
import com.pawcare.model.KennelType;
import com.pawcare.model.RescheduleHistory;
import com.pawcare.model.Stay;
import com.pawcare.model.StayStatus;
import com.pawcare.repository.RescheduleHistoryRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {
  public static final int MAX_CAPACITY_PER_TYPE = 4;
  public static final int MAX_RESCHEDULES = 2;
  private static final String LOYALTY_CODE = "PAW10";
  private static final int LOYALTY_MIN_NIGHTS = 2;
  private static final int LOYALTY_PERCENT = 10;
  private static final int LOYALTY_MAX_DISCOUNT = 100_000;

  private final StayRepository stayRepository;
  private final RescheduleHistoryRepository historyRepository;
  private final String configuredToday;

  public StayService(
      StayRepository stayRepository,
      RescheduleHistoryRepository historyRepository,
      @Value("${pawcare.today:2026-12-20}") String configuredToday) {
    this.stayRepository = stayRepository;
    this.historyRepository = historyRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Stay> listStays(String statusFilter, String petName) {
    List<Stay> stays = stayRepository.findAllByOrderByIdAsc();
    if (statusFilter != null && !statusFilter.isEmpty()) {
      StayStatus targetStatus = parseStatus(statusFilter);
      stays = stays.stream().filter(stay -> stay.getStatus() == targetStatus).toList();
    }
    String keyword = petName == null ? "" : petName.strip().toLowerCase(Locale.ROOT);
    if (!keyword.isEmpty()) {
      stays = stays.stream()
          .filter(stay -> stay.getPetName().toLowerCase(Locale.ROOT).contains(keyword))
          .toList();
    }
    return stays;
  }

  private StayStatus parseStatus(String raw) {
    try {
      return StayStatus.valueOf(raw);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "status must be BOOKED, CANCELLED or COMPLETED");
    }
  }

  private Stay findBookedStay(Long stayId) {
    Stay stay = findStay(stayId);
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be changed");
    }
    return stay;
  }

  private Stay findStay(Long stayId) {
    return stayRepository.findById(stayId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found"));
  }

  @Transactional
  public Stay cancelStay(Long stayId) {
    Stay stay = findBookedStay(stayId);
    stay.setStatus(StayStatus.CANCELLED);
    return stayRepository.save(stay);
  }

  @Transactional
  public RescheduleResponse rescheduleStay(Long stayId, String rawNewDate) {
    LocalDate newDate = parseStrictDate(rawNewDate, "newDate");
    Stay stay = findBookedStay(stayId);
    LocalDate today = getToday();
    LocalDate oldDate = stay.getCheckInDate();
    if (newDate.equals(oldDate) || newDate.isBefore(today)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newDate must differ from current date and not be before today");
    }
    int daysNotice = (int) ChronoUnit.DAYS.between(today, oldDate);
    if (daysNotice < 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-in date has passed");
    }
    if (stay.getRescheduleCount() >= MAX_RESCHEDULES) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum reschedule limit reached");
    }
    requireCapacity(newDate, stay.getKennelType());

    int fee = rescheduleFee(stay.getTotalPrice(), daysNotice);
    stay.setCheckInDate(newDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    stayRepository.save(stay);
    historyRepository.save(new RescheduleHistory(stayId, oldDate, newDate, daysNotice, fee, today));
    return new RescheduleResponse(stay, fee, historyRepository.findByStayIdOrderByIdAsc(stayId));
  }

  public List<RescheduleHistory> getHistory(Long stayId) {
    findStay(stayId);
    return historyRepository.findByStayIdOrderByIdAsc(stayId);
  }

  private int rescheduleFee(int totalPrice, int daysNotice) {
    if (daysNotice >= 3) {
      return 0;
    }
    return percentOf(totalPrice, daysNotice == 0 ? 30 : 15);
  }

  /** Half-up rounding to whole VND. */
  private int percentOf(int amount, int percent) {
    return (int) ((amount * (long) percent + 50) / 100);
  }

  private void requireCapacity(LocalDate date, KennelType kennelType) {
    long used = stayRepository.countByCheckInDateAndKennelTypeAndStatus(date, kennelType, StayStatus.BOOKED);
    if (used >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "No available kennels for this date");
    }
  }

  @Transactional
  public Stay completeStay(Long stayId, String loyaltyCode) {
    Stay stay = findBookedStay(stayId);
    LocalDate today = getToday();
    if (stay.getCheckInDate().isAfter(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Check-in date has not arrived yet");
    }
    int discount = loyaltyDiscount(stay, loyaltyCode);
    stay.setDiscount(discount);
    stay.setFinalAmount(stay.getTotalPrice() + stay.getTotalFee() - discount);
    stay.setStatus(StayStatus.COMPLETED);
    stay.setCompletedDate(today);
    return stayRepository.save(stay);
  }

  private int loyaltyDiscount(Stay stay, String loyaltyCode) {
    String code = loyaltyCode == null ? "" : loyaltyCode.strip();
    if (code.isEmpty()) {
      return 0;
    }
    if (!LOYALTY_CODE.equals(code)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid loyalty code");
    }
    if (stay.getNights() < LOYALTY_MIN_NIGHTS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "PAW10 requires at least 2 nights");
    }
    return Math.min(percentOf(stay.getTotalPrice(), LOYALTY_PERCENT), LOYALTY_MAX_DISCOUNT);
  }

  public DailyReport dailyReport(String rawDate) {
    LocalDate date = parseStrictDate(rawDate, "date");
    List<Stay> completed = stayRepository.findByStatusAndCompletedDate(StayStatus.COMPLETED, date);
    return new DailyReport(
        date,
        new DailyReport.Capacity(kennelUsage(date, KennelType.SMALL), kennelUsage(date, KennelType.LARGE)),
        new DailyReport.Revenue(
            completed.size(),
            completed.stream().mapToLong(Stay::getTotalPrice).sum(),
            completed.stream().mapToLong(Stay::getTotalFee).sum(),
            completed.stream().mapToLong(Stay::getDiscount).sum(),
            completed.stream().mapToLong(Stay::getFinalAmount).sum()));
  }

  private DailyReport.KennelUsage kennelUsage(LocalDate date, KennelType kennelType) {
    long booked = stayRepository.countByCheckInDateAndKennelTypeAndStatus(date, kennelType, StayStatus.BOOKED);
    return new DailyReport.KennelUsage(booked, Math.max(0, MAX_CAPACITY_PER_TYPE - booked));
  }

  public Stay createStay(CreateStayRequest request) {
    if (request == null || request.getPetName() == null || request.getPetName().isBlank()
        || request.getOwnerName() == null || request.getOwnerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "petName and ownerName are required");
    }
    KennelType kennelType;
    try {
      kennelType = KennelType.valueOf(request.getKennelType());
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kennelType must be SMALL or LARGE");
    }
    LocalDate checkInDate = parseStrictDate(request.getCheckInDate(), "checkInDate");
    if (checkInDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot book a date in the past");
    }
    if (request.getNights() == null || request.getNights() < 1 || request.getNights() > 30) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "nights must be between 1 and 30");
    }
    requireCapacity(checkInDate, kennelType);

    Stay stay = new Stay();
    stay.setPetName(request.getPetName().trim());
    stay.setOwnerName(request.getOwnerName().trim());
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(request.getNights());
    stay.setTotalPrice(kennelType.getPricePerNight() * request.getNights());
    stay.setStatus(StayStatus.BOOKED);
    return stayRepository.save(stay);
  }
}
