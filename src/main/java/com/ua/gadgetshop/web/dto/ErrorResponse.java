package com.ua.gadgetshop.web.dto;

import java.util.List;

/** Єдиний формат тіла помилки. */
public record ErrorResponse(int status, String error, String message, List<String> details) {}
