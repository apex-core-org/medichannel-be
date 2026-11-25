package com.medichannel.api.mappers;

import com.medichannel.api.dto.response.NotificationResponse;
import com.medichannel.api.entities.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getSession() != null ? notification.getSession().getId() : null,
                notification.getAppointment() != null ? notification.getAppointment().getId() : null,
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
