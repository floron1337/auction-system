package com.auction.model;

import java.util.Objects;

public class Address {
    private String street;
    private String city;
    private String country;
    private String postalCode;

    public Address(String street, String city, String country, String postalCode) {
        this.street = street;
        this.city = city;
        this.country = country;
        this.postalCode = postalCode;
    }

    public Address() {}

    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Address a)) return false;
        return Objects.equals(street, a.street)
                && Objects.equals(city, a.city)
                && Objects.equals(country, a.country)
                && Objects.equals(postalCode, a.postalCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(street, city, country, postalCode);
    }

    @Override
    public String toString() {
        return street + ", " + city + ", " + country + " " + postalCode;
    }
}
