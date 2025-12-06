package io.turntabl.tlc.marketdata.dto;

public record ApiErrorResponse<T>(String message, T errors) {
}
