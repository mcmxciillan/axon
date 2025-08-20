package com.mcmxciillan.axon.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Provider {
    @Id
    private String npi;
    private String firstName;
    private String lastName;
    private char sex;
    private String credential;
    private String phoneNumber;
    private char status;
    private String address;
    private String city;
    private String state;
    private String zipcode;
}