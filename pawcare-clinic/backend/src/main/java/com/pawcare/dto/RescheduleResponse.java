package com.pawcare.dto;

import com.pawcare.model.RescheduleHistory;
import com.pawcare.model.Stay;
import java.util.List;

public record RescheduleResponse(Stay stay, int fee, List<RescheduleHistory> history) {}
