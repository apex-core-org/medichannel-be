package com.medichannel.api.mappers;

import com.medichannel.api.dto.response.NotificationResponse;
import com.medichannel.api.entities.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification notification) {
        Long sessionId = null;
        String sessionType = null;
        if (notification.getSession() != null) {
            sessionId = notification.getSession().getId();
            sessionType = notification.getSession().getSessionType();
        } else if (notification.getAppointment() != null
                && notification.getAppointment().getSession() != null) {
            sessionId = notification.getAppointment().getSession().getId();
            sessionType = notification.getAppointment().getSession().getSessionType();
        }

        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                sessionId,
                notification.getAppointment() != null ? notification.getAppointment().getId() : null,
                sessionType,
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
