package io.turntabl.tlc.marketdata.dto;

public record ApiResponse<T>(T data, String message) {
}
