
package com.marketplace.ms1.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Document(collection = "sellers")
public class Seller {

    @Id
    private String id;

    @NotBlank(message = "Seller name is required")
    private String name;

    @NotBlank(message = "Business name is required")
    private String businessName;

    @NotBlank(message = "Email address is required")
    @Email(message = "Enter a valid email address")
    private String email;

    @NotBlank(message = "Phone number is required")
    @Pattern(
        // 10-digit North American number, optionally with +1 and spaces, dashes, dots or brackets
        regexp = "^(\\+?1[ .-]?)?\\(?[0-9]{3}\\)?[ .-]?[0-9]{3}[ .-]?[0-9]{4}$",
        message = "Enter a 10-digit phone number, e.g. 416-555-0123"
    )
    private String phone;

    @NotBlank(message = "Business address is required")
    private String businessAddress;

    private LocalDateTime registrationDate;

    @Pattern(
    	    regexp = "Active|Inactive",
    	    message = "Status must be Active or Inactive"
    	)
    	private String status;

    // Default constructor
    public Seller() {
        this.registrationDate = LocalDateTime.now();
        this.status = "Active";
    }

    // Parameterized constructor
    public Seller(String name, String businessName, String email,
                  String phone, String businessAddress) {

        this.name = name;
        this.businessName = businessName;
        this.email = email;
        this.phone = phone;
        this.businessAddress = businessAddress;
        this.registrationDate = LocalDateTime.now();
        this.status = "Active";
    }

    // Getters and Setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getBusinessAddress() {
        return businessAddress;
    }

    public void setBusinessAddress(String businessAddress) {
        this.businessAddress = businessAddress;
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public void setRegistrationDate(LocalDateTime registrationDate) {
        this.registrationDate = registrationDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
