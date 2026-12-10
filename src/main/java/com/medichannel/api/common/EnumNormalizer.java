package com.medichannel.api.common;

import com.medichannel.api.exceptions.BadRequestException;

/**
 * Safe enum parsing for request query/body values.
 */
public final class EnumNormalizer {

    private EnumNormalizer() {
    }

    public static <E extends Enum<E>> E require(String raw, Class<E> type, String field) {
        if (raw == null || raw.isBlank()) {
            throw new BadRequestException(field + " is required");
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(field + " is invalid");
        }
    }

    /**
     * @return enum constant name, or null when raw is blank
     */
    public static <E extends Enum<E>> String optionalName(String raw, Class<E> type, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return require(raw, type, field).name();
    }
}
