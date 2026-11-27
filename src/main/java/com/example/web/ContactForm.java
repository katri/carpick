package com.example.web;

import io.micronaut.serde.annotation.Serdeable;

import java.util.ArrayList;
import java.util.List;

@Serdeable
public class ContactForm {

    private String fullName;
    private String phone;
    private List<Long> carBrandIds = new ArrayList<>();
    private String validDrivingLicense;

    /** Present when editing; blank or omitted for a new submission. */
    private String submissionId;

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

    public String getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(String submissionId) {
        this.submissionId = submissionId;
    }

    public Long resolvedSubmissionId() {
        if (submissionId == null || submissionId.isBlank()) {
            return null;
        }
        return Long.parseLong(submissionId);
    }
}