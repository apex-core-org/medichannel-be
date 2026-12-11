package com.medichannel.api.websocket;

public final class WsMessageType {

    public static final String CONNECTED = "CONNECTED";
    public static final String NOTIFICATION = "NOTIFICATION";
    public static final String QUEUE_UPDATE = "QUEUE_UPDATE";
    public static final String APPOINTMENT_UPDATE = "APPOINTMENT_UPDATE";
    public static final String MESSAGE = "MESSAGE";
    public static final String TYPING = "TYPING";
    public static final String ERROR = "ERROR";
    public static final String PING = "PING";
    public static final String PONG = "PONG";

    private WsMessageType() {
    }
}
