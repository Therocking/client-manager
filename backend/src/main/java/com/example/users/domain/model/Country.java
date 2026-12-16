package com.example.users.domain.model;

import java.util.List;

public record Country(String isoCode, String name, String capitalCity, String phoneCode, String continentCode,
                      String currencyCode, String flagUrl, List<Language> languages) {

    public record Language(String isoCode, String name) {}
}
