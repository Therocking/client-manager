package com.example.users.domain.model;

import java.util.List;

public record PostalCode(String countryCode, String country, String postalCode, List<Place> places) {

    public record Place(String name, String state, String latitude, String longitude) {}
}
