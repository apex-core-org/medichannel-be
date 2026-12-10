package com.medichannel.api.services;

import com.medichannel.api.dto.response.manager.AppointmentsPerDayResponse;
import com.medichannel.api.dto.response.manager.DoctorRatingReportResponse;
import com.medichannel.api.dto.response.manager.ManagerDashboardResponse;
import com.medichannel.api.dto.response.manager.ManagerDashboardSessionResponse;
import com.medichannel.api.dto.response.manager.NoShowRateResponse;
import com.medichannel.api.dto.response.manager.RevenuePeriodResponse;
import com.medichannel.api.dto.response.manager.SessionTypesReportResponse;
import com.medichannel.api.dto.response.manager.TopDoctorReportResponse;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.ChannelSessionRepository;
import com.medichannel.api.repositories.FeedbackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ManagerDashboardService {

    private static final ZoneId COLOMBO = ZoneId.of("Asia/Colombo");

    private final ChannelSessionRepository channelSessionRepository;
    private final AppointmentRepository appointmentRepository;
    private final FeedbackRepository feedbackRepository;

    @Transactional(readOnly = true)
    public ManagerDashboardResponse getDashboard() {
        LocalDate today = LocalDate.now(COLOMBO);
        List<ChannelSession> sessions = channelSessionRepository.findBySessionDateOrdered(today);

        List<ManagerDashboardSessionResponse> todaySessions = sessions.stream()
                .map(session -> new ManagerDashboardSessionResponse(
                        session.getId(),
                        session.getDoctor() != null ? session.getDoctor().getDisplayName() : null,
                        session.getSessionType(),
                        session.getStartTime(),
                        session.getStatus(),
                        session.getNowServingNumber(),
                        session.getLastNumberIssued(),
                        session.getMaxPatients()
                ))
                .toList();

        BigDecimal revenueToday = appointmentRepository.sumPaidRevenueOnDate(today);
        return new ManagerDashboardResponse(
                todaySessions,
                appointmentRepository.countNonCancelledOnDate(today),
                appointmentRepository.countNoShowsOnDate(today),
                revenueToday != null ? revenueToday : BigDecimal.ZERO
        );
    }

    @Transactional(readOnly = true)
    public List<AppointmentsPerDayResponse> appointmentsPerDay(LocalDate from, LocalDate to) {
        DateRange range = normaliseRange(from, to);
        List<AppointmentsPerDayResponse> result = new ArrayList<>();
        for (Object[] row : appointmentRepository.countAppointmentsPerDay(range.from(), range.to())) {
            result.add(new AppointmentsPerDayResponse(
                    (LocalDate) row[0],
                    ((Number) row[1]).longValue()
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public SessionTypesReportResponse sessionTypes(LocalDate from, LocalDate to) {
        DateRange range = normaliseRange(from, to);
        long physical = 0L;
        long online = 0L;
        for (Object[] row : appointmentRepository.countBySessionType(range.from(), range.to())) {
            String type = String.valueOf(row[0]);
            long count = ((Number) row[1]).longValue();
            if ("PHYSICAL".equalsIgnoreCase(type)) {
                physical = count;
            } else if ("ONLINE".equalsIgnoreCase(type)) {
                online = count;
            }
        }
        return new SessionTypesReportResponse(physical, online);
    }

    @Transactional(readOnly = true)
    public NoShowRateResponse noShowRate(LocalDate from, LocalDate to) {
        DateRange range = normaliseRange(from, to);
        List<Object[]> rows = appointmentRepository.countNoShowAndSeen(range.from(), range.to());
        Object[] row = rows.isEmpty() ? null : rows.getFirst();
        long noShow = row == null || row[0] == null ? 0L : ((Number) row[0]).longValue();
        long seen = row == null || row[1] == null ? 0L : ((Number) row[1]).longValue();
        BigDecimal rate = seen == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(noShow)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(seen), 2, RoundingMode.HALF_UP);
        return new NoShowRateResponse(noShow, seen, rate);
    }

    @Transactional(readOnly = true)
    public List<RevenuePeriodResponse> revenue(LocalDate from, LocalDate to, String groupBy) {
        DateRange range = normaliseRange(from, to);
        String mode = groupBy == null || groupBy.isBlank() ? "day" : groupBy.trim().toLowerCase();
        if (!mode.equals("day") && !mode.equals("month")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "groupBy must be day or month");
        }

        List<Object[]> rows = mode.equals("month")
                ? appointmentRepository.sumRevenueByMonth(range.from(), range.to())
                : appointmentRepository.sumRevenueByDay(range.from(), range.to());

        List<RevenuePeriodResponse> result = new ArrayList<>();
        for (Object[] row : rows) {
            result.add(new RevenuePeriodResponse(
                    String.valueOf(row[0]),
                    toBigDecimal(row[1])
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<TopDoctorReportResponse> topDoctors(LocalDate from, LocalDate to, Integer limit) {
        DateRange range = normaliseRange(from, to);
        int size = limit == null || limit < 1 ? 5 : Math.min(limit, 50);
        List<TopDoctorReportResponse> result = new ArrayList<>();
        for (Object[] row : appointmentRepository.findTopDoctors(range.from(), range.to(), size)) {
            result.add(new TopDoctorReportResponse(
                    ((Number) row[0]).longValue(),
                    String.valueOf(row[1]),
                    row[2] == null ? 0L : ((Number) row[2]).longValue(),
                    row[3] == null ? null : toBigDecimal(row[3]).setScale(2, RoundingMode.HALF_UP)
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<DoctorRatingReportResponse> doctorRatings(LocalDate from, LocalDate to) {
        DateRange range = normaliseRange(from, to);
        List<DoctorRatingReportResponse> result = new ArrayList<>();
        for (Object[] row : feedbackRepository.averageRatingsByDoctor(range.from(), range.to())) {
            result.add(new DoctorRatingReportResponse(
                    ((Number) row[0]).longValue(),
                    String.valueOf(row[1]),
                    row[2] == null ? null : toBigDecimal(row[2]).setScale(2, RoundingMode.HALF_UP),
                    row[3] == null ? 0L : ((Number) row[3]).longValue()
            ));
        }
        return result;
    }

    private DateRange normaliseRange(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(COLOMBO);
        LocalDate start = from != null ? from : end.minusDays(29);
        if (start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "from must be on or before to");
        }
        return new DateRange(start, end);
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        return new BigDecimal(value.toString());
    }

    private record DateRange(LocalDate from, LocalDate to) {
    }
}
