package com.example.users.infrastructure.web.dto.response;

import com.example.users.domain.model.Country;

import java.util.List;

public record CountryResponse(String isoCode, String name, String capitalCity, String phoneCode,
                              String continentCode, String currencyCode, String flagUrl,
                              List<LanguageResponse> languages) {

    public record LanguageResponse(String isoCode, String name) {}

    public static CountryResponse from(Country country) {
        List<LanguageResponse> languages = country.languages().stream()
                .map(l -> new LanguageResponse(l.isoCode(), l.name()))
                .toList();
        return new CountryResponse(country.isoCode(), country.name(), country.capitalCity(), country.phoneCode(),
                country.continentCode(), country.currencyCode(), country.flagUrl(), languages);
    }
}
