package com.gscorp.dv1.operations.shifts.application;

import java.util.List;
import java.util.UUID;

import com.gscorp.dv1.operations.shifts.web.dto.statistics.ShiftsCountDto;
import com.gscorp.dv1.operations.shifts.web.dto.statistics.ProjectSiteShiftsSummaryDto;

public interface ShiftStatService {

    List<ProjectSiteShiftsSummaryDto> getLast24hoursProjectSiteShiftsSummary (
                                                    UUID userExternalId,
                                                    String zoneIdStr);

    List<ProjectSiteShiftsSummaryDto> getNext24hoursProjectSiteShiftsSummary (
                                                    UUID userExternalId,
                                                    String zoneIdStr);

    List<ShiftsCountDto> getShiftsCountLast24Hours(
                                                UUID userExternalId);

    List<ShiftsCountDto> getShiftsCountNext24Hours(
                                                UUID userExternalId);

}
