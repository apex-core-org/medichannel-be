package com.medichannel.api.mappers;

import com.medichannel.api.dto.response.appointment.AppointmentResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.Room;
import com.medichannel.api.security.crypto.AesGcmService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

@Component
@RequiredArgsConstructor
public class AppointmentMapper {

    private final AesGcmService aesGcmService;

    public AppointmentResponse toResponse(Appointment appointment, boolean includeReason) {
        ChannelSession session = appointment.getSession();
        Doctor doctor = session.getDoctor();
        Room room = session.getRoom();
        Patient patient = appointment.getPatient();

        LocalTime estimatedTime = session.getStartTime()
                .plusMinutes((long) (appointment.getAppointmentNumber() - 1) * session.getMinutesPerPatient()
                        + session.getDelayMinutes());

        Integer patientsBeforeMe = null;
        if (session.getNowServingNumber() >= 0
                && appointment.getAppointmentNumber() > session.getNowServingNumber()) {
            patientsBeforeMe = appointment.getAppointmentNumber() - session.getNowServingNumber() - 1;
            if (patientsBeforeMe < 0) {
                patientsBeforeMe = 0;
            }
        }

        String patientName = null;
        if (patient.getUser() != null && patient.getUser().getFullNameEnc() != null) {
            try {
                patientName = aesGcmService.decrypt(patient.getUser().getFullNameEnc());
            } catch (RuntimeException ignored) {
                patientName = null;
            }
        }

        String reason = null;
        if (includeReason && appointment.getReasonEnc() != null) {
            reason = aesGcmService.decrypt(appointment.getReasonEnc());
        }

        return AppointmentResponse.builder()
                .id(appointment.getId())
                .bookingReference(appointment.getBookingReference())
                .appointmentNumber(appointment.getAppointmentNumber())
                .estimatedTime(estimatedTime)
                .status(appointment.getStatus())
                .paymentStatus(appointment.getPaymentStatus())
                .paymentMethod(appointment.getPaymentMethod())
                .feeAmount(appointment.getFeeAmount())
                .paidAt(appointment.getPaidAt())
                .bookedAt(appointment.getBookedAt())
                .arrivedAt(appointment.getArrivedAt())
                .cancelledAt(appointment.getCancelledAt())
                .cancelReason(appointment.getCancelReason())
                .reason(reason)
                .sessionId(session.getId())
                .sessionDate(session.getSessionDate())
                .sessionStartTime(session.getStartTime())
                .sessionEndTime(session.getEndTime())
                .sessionType(session.getSessionType())
                .sessionStatus(session.getStatus())
                .sessionDelayMinutes(session.getDelayMinutes())
                .minutesPerPatient(session.getMinutesPerPatient())
                .nowServingNumber(session.getNowServingNumber())
                .roomId(room != null ? room.getId() : null)
                .roomCode(room != null ? room.getRoomCode() : null)
                .roomName(room != null ? room.getName() : null)
                .doctorId(doctor.getId())
                .doctorName(doctor.getDisplayName())
                .patientId(patient.getId())
                .patientName(patientName)
                .patientsBeforeMe(patientsBeforeMe)
                .build();
    }
}
