package io.turntabl.tlc.marketdata.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateExchangeRequest(
        @NotBlank(message = "Exchange code is required") String code,
        @NotBlank(message = "Exchange name is required") String name,
        @NotBlank(message = "Exchange url is required") String url) {
}
