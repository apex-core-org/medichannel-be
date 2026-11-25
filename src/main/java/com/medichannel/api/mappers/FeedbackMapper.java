package com.medichannel.api.mappers;

import com.medichannel.api.dto.response.feedback.FeedbackResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.Feedback;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.security.crypto.AesGcmService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeedbackMapper {

    private final AesGcmService aesGcmService;

    public FeedbackResponse toResponse(Feedback feedback) {
        Appointment appointment = feedback.getAppointment();
        return FeedbackResponse.builder()
                .id(feedback.getId())
                .appointmentId(appointment != null ? appointment.getId() : null)
                .doctorId(feedback.getDoctor().getId())
                .doctorName(feedback.getDoctor().getDisplayName())
                .patientId(feedback.getPatient().getId())
                .patientName(decryptPatientName(feedback.getPatient()))
                .sessionId(appointment != null && appointment.getSession() != null
                        ? appointment.getSession().getId()
                        : null)
                .sessionDate(appointment != null && appointment.getSession() != null
                        ? appointment.getSession().getSessionDate()
                        : null)
                .rating(feedback.getRating())
                .comment(feedback.getComment())
                .status(feedback.getStatus())
                .createdAt(feedback.getCreatedAt())
                .build();
    }

    private String decryptPatientName(Patient patient) {
        if (patient == null || patient.getUser() == null || patient.getUser().getFullNameEnc() == null) {
            return null;
        }
        try {
            return aesGcmService.decrypt(patient.getUser().getFullNameEnc());
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
