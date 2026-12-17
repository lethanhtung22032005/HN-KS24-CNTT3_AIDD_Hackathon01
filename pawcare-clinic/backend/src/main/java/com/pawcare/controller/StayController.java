package com.pawcare.controller;

import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.RescheduleRequest;
import com.pawcare.dto.RescheduleResponse;
import com.pawcare.model.RescheduleHistory;
import com.pawcare.model.Stay;
import com.pawcare.service.StayService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stays")
public class StayController {
  private final StayService stayService;

  public StayController(StayService stayService) {
    this.stayService = stayService;
  }

  @GetMapping
  public Map<String, List<Stay>> listStays(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String petName) {
    return Map.of("stays", stayService.listStays(status, petName));
  }

  @PostMapping("/{id}/cancel")
  public Map<String, Stay> cancelStay(@PathVariable Long id) {
    return Map.of("stay", stayService.cancelStay(id));
  }

  @PostMapping("/{id}/reschedule")
  public RescheduleResponse rescheduleStay(@PathVariable Long id, @RequestBody RescheduleRequest request) {
    return stayService.rescheduleStay(id, request.newDate());
  }

  @GetMapping("/{id}/history")
  public Map<String, List<RescheduleHistory>> getHistory(@PathVariable Long id) {
    return Map.of("history", stayService.getHistory(id));
  }

  @PostMapping("/{id}/complete")
  public Map<String, Stay> completeStay(
      @PathVariable Long id, @RequestBody(required = false) CompleteStayRequest request) {
    String loyaltyCode = request == null ? null : request.loyaltyCode();
    return Map.of("stay", stayService.completeStay(id, loyaltyCode));
  }

  @PostMapping
  public ResponseEntity<Map<String, Stay>> createStay(@RequestBody CreateStayRequest request) {
    Stay created = stayService.createStay(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("stay", created));
  }
}
