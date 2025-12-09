package com.turntabl.order_processing_service.services;

import java.util.Collections;
import java.util.List;

import com.turntabl.order_processing_service.dtos.ExchangeUrlResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.turntabl.order_processing_service.dtos.ApiResponse;
import com.turntabl.order_processing_service.dtos.ExchangeResponse;
import com.turntabl.order_processing_service.dtos.ModifyOrderRequest;
import com.turntabl.order_processing_service.exceptions.EntityNotFoundException;
import com.turntabl.order_processing_service.exceptions.ExternalServiceException;

@Service
public class ExchangeService {
    private final RestTemplate restTemplate;

    @Value("${endpoint.market-data}")
    private String internalEndpointUrl;

    @Value("${exchange.private-key}")
    private String privateKey;

    public ExchangeService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public ExchangeResponse findExchangeById(String exchangeId) {
        ParameterizedTypeReference<ApiResponse<ExchangeResponse>> responseType = new ParameterizedTypeReference<ApiResponse<ExchangeResponse>>() {
        };

        String url = internalEndpointUrl + "/exchanges/" + exchangeId;
        ResponseEntity<ApiResponse<ExchangeResponse>> responseEntity = restTemplate.exchange(url, HttpMethod.GET,
                null,
                responseType);
        if (responseEntity.getStatusCode().is4xxClientError() || responseEntity.getStatusCode().is5xxServerError()
                || responseEntity.getStatusCode().is3xxRedirection())
            throw new EntityNotFoundException(responseEntity.getBody().message());

        return responseEntity.getBody().data();
    }

    public List<ExchangeUrlResponse> getAllExchangesLink() {
        ParameterizedTypeReference<ApiResponse<List<ExchangeResponse>>> responseType = new ParameterizedTypeReference<ApiResponse<List<ExchangeResponse>>>() {
        };

        String url = internalEndpointUrl + "/exchanges";
        ResponseEntity<ApiResponse<List<ExchangeResponse>>> responseEntity = restTemplate.exchange(url, HttpMethod.GET,
                null,
                responseType);
        if (responseEntity.getStatusCode().is4xxClientError() || responseEntity.getStatusCode().is5xxServerError()
                || responseEntity.getStatusCode().is3xxRedirection()) {
            throw new EntityNotFoundException(responseEntity.getBody().message());
        }

        return responseEntity.getBody().data().stream().map(data -> new ExchangeUrlResponse(data.id(), data.url())).toList();
    }

    public Boolean modifyExchangeOrder(String exchangeUrl, String orderId, ModifyOrderRequest requestBody) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));
        HttpEntity<ModifyOrderRequest> requestEntity = new HttpEntity<>(requestBody, headers);

        ParameterizedTypeReference<Boolean> responseType = new ParameterizedTypeReference<Boolean>() {
        };
        String url = String.format("%s/%s/order/%s", exchangeUrl, privateKey, orderId);
        ResponseEntity<Boolean> responseEntity = restTemplate.exchange(url, HttpMethod.POST, requestEntity,
                responseType);

        if (responseEntity.getStatusCode().is4xxClientError() || responseEntity.getStatusCode().is5xxServerError())
            throw new ExternalServiceException("Internal service error on exchange server");

        return responseEntity.getBody();
    }

    public Boolean cancelExchangeOrder(String exchangeUrl, String orderId) {
        ParameterizedTypeReference<Boolean> responseType = new ParameterizedTypeReference<Boolean>() {
        };
        String url = String.format("%s/%s/order/%s", exchangeUrl, privateKey, orderId);
        ResponseEntity<Boolean> responseEntity = restTemplate.exchange(url, HttpMethod.DELETE,
                null,
                responseType);
        if (responseEntity.getStatusCode().is4xxClientError() || responseEntity.getStatusCode().is5xxServerError())
            throw new ExternalServiceException("Internal service error on exchange server");

        return responseEntity.getBody();
    }
}
