package com.medichannel.api.websocket;

import tools.jackson.databind.JsonNode;

public record WsEnvelope(String type, JsonNode payload) {
}
