package com.example.users.infrastructure.web.dto.response;

import com.example.users.domain.model.PostalCode;

import java.util.List;

public record PostalCodeResponse(String countryCode, String country, String postalCode, List<PlaceResponse> places) {

    public record PlaceResponse(String name, String state, String latitude, String longitude) {}

    public static PostalCodeResponse from(PostalCode postalCode) {
        List<PlaceResponse> places = postalCode.places().stream()
                .map(p -> new PlaceResponse(p.name(), p.state(), p.latitude(), p.longitude()))
                .toList();
        return new PostalCodeResponse(postalCode.countryCode(), postalCode.country(), postalCode.postalCode(), places);
    }
}
