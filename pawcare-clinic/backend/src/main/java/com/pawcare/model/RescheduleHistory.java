package com.pawcare.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "reschedule_history")
public class RescheduleHistory {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "stay_id", nullable = false)
  private Long stayId;

  @Column(name = "old_date", nullable = false)
  private LocalDate oldDate;

  @Column(name = "new_date", nullable = false)
  private LocalDate newDate;

  @Column(name = "days_notice", nullable = false)
  private int daysNotice;

  @Column(nullable = false)
  private int fee;

  @Column(name = "changed_on", nullable = false)
  private LocalDate changedOn;

  protected RescheduleHistory() {}

  public RescheduleHistory(Long stayId, LocalDate oldDate, LocalDate newDate, int daysNotice, int fee, LocalDate changedOn) {
    this.stayId = stayId;
    this.oldDate = oldDate;
    this.newDate = newDate;
    this.daysNotice = daysNotice;
    this.fee = fee;
    this.changedOn = changedOn;
  }

  public Long getId() { return id; }
  public Long getStayId() { return stayId; }
  public LocalDate getOldDate() { return oldDate; }
  public LocalDate getNewDate() { return newDate; }
  public int getDaysNotice() { return daysNotice; }
  public int getFee() { return fee; }
  public LocalDate getChangedOn() { return changedOn; }
}
