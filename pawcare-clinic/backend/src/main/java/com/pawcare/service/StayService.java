package com.pawcare.service;

import com.pawcare.dto.CreateStayRequest;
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
