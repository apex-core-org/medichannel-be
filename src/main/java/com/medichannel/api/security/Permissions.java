package com.medichannel.api.security;

/**
 * Module READ / WRITE / UPDATE permission codes (seeded in R__02_permissions.sql).
 */
public final class Permissions {

    private Permissions() {
    }

    public static final String USER_READ = "USER_READ";
    public static final String USER_WRITE = "USER_WRITE";
    public static final String USER_UPDATE = "USER_UPDATE";

    public static final String ROLE_READ = "ROLE_READ";
    public static final String ROLE_WRITE = "ROLE_WRITE";
    public static final String ROLE_UPDATE = "ROLE_UPDATE";

    public static final String ACCESS_READ = "ACCESS_READ";
    public static final String ACCESS_UPDATE = "ACCESS_UPDATE";

    public static final String SPECIALISATION_READ = "SPECIALISATION_READ";
    public static final String SPECIALISATION_WRITE = "SPECIALISATION_WRITE";
    public static final String SPECIALISATION_UPDATE = "SPECIALISATION_UPDATE";

    public static final String ROOM_READ = "ROOM_READ";
    public static final String ROOM_WRITE = "ROOM_WRITE";
    public static final String ROOM_UPDATE = "ROOM_UPDATE";

    public static final String DOCTOR_PROFILE_READ = "DOCTOR_PROFILE_READ";
    public static final String DOCTOR_PROFILE_WRITE = "DOCTOR_PROFILE_WRITE";
    public static final String DOCTOR_PROFILE_UPDATE = "DOCTOR_PROFILE_UPDATE";

    public static final String SESSION_READ = "SESSION_READ";
    public static final String SESSION_WRITE = "SESSION_WRITE";
    public static final String SESSION_UPDATE = "SESSION_UPDATE";

    public static final String QUEUE_READ = "QUEUE_READ";
    public static final String QUEUE_WRITE = "QUEUE_WRITE";
    public static final String QUEUE_UPDATE = "QUEUE_UPDATE";

    public static final String RECEPTION_READ = "RECEPTION_READ";
    public static final String RECEPTION_WRITE = "RECEPTION_WRITE";
    public static final String RECEPTION_UPDATE = "RECEPTION_UPDATE";

    public static final String CONTENT_READ = "CONTENT_READ";
    public static final String CONTENT_WRITE = "CONTENT_WRITE";
    public static final String CONTENT_UPDATE = "CONTENT_UPDATE";

    public static final String REPORT_READ = "REPORT_READ";
    public static final String AUDIT_READ = "AUDIT_READ";

    public static final String APPOINTMENT_READ = "APPOINTMENT_READ";
    public static final String APPOINTMENT_WRITE = "APPOINTMENT_WRITE";
    public static final String APPOINTMENT_UPDATE = "APPOINTMENT_UPDATE";

    public static final String CONSULTATION_READ = "CONSULTATION_READ";
    public static final String CONSULTATION_WRITE = "CONSULTATION_WRITE";

    public static final String PROFILE_READ = "PROFILE_READ";
    public static final String PROFILE_UPDATE = "PROFILE_UPDATE";
}
