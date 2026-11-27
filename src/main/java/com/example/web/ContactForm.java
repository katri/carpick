package com.example.web;

import io.micronaut.serde.annotation.Serdeable;

import java.util.ArrayList;
import java.util.List;

@Serdeable
public class ContactForm {

    private String fullName;
    private String phone;
    private List<Long> carBrandIds = new ArrayList<>();
    /** Form value {@code "true"} / {@code "false"}, or null when nothing selected. */
    private String validDrivingLicense;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public List<Long> getCarBrandIds() {
        return carBrandIds;
    }

    public void setCarBrandIds(List<Long> carBrandIds) {
        this.carBrandIds = carBrandIds != null ? carBrandIds : new ArrayList<>();
    }

    public String getValidDrivingLicense() {
        return validDrivingLicense;
    }

    public void setValidDrivingLicense(String validDrivingLicense) {
        this.validDrivingLicense = validDrivingLicense;
    }
}