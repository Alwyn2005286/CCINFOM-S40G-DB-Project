package org.example;

import java.time.LocalDate;

public class Applicant {

    private String applNo;
    private String lastName;
    private String firstName;
    private String midName;        // null if none
    private LocalDate birthDate;
    private String address;
    private String locCode;
    private String locName;
    private String phone;          // null if none
    private LocalDate regDate;

    public Applicant() {
    }

    public Applicant(String applNo, String lastName, String firstName, String midName,
                     LocalDate birthDate, String address, String locCode, String locName,
                     String phone, LocalDate regDate) {
        this.applNo = applNo;
        this.lastName = lastName;
        this.firstName = firstName;
        this.midName = midName;
        this.birthDate = birthDate;
        this.address = address;
        this.locCode = locCode;
        this.locName = locName;
        this.phone = phone;
        this.regDate = regDate;
    }

    public String getApplNo()       { return applNo; }
    public String getLastName()     { return lastName; }
    public String getFirstName()    { return firstName; }
    public String getMidName()      { return midName; }
    public LocalDate getBirthDate() { return birthDate; }
    public String getAddress()      { return address; }
    public String getLocCode()      { return locCode; }
    public String getLocName()      { return locName; }
    public String getPhone()        { return phone; }
    public LocalDate getRegDate()   { return regDate; }

    public void setApplNo(String applNo)         { this.applNo = applNo; }
    public void setLastName(String lastName)     { this.lastName = lastName; }
    public void setFirstName(String firstName)   { this.firstName = firstName; }
    public void setMidName(String midName)       { this.midName = midName; }
    public void setBirthDate(LocalDate birthDate){ this.birthDate = birthDate; }
    public void setAddress(String address)       { this.address = address; }
    public void setLocCode(String locCode)       { this.locCode = locCode; }
    public void setLocName(String locName)       { this.locName = locName; }
    public void setPhone(String phone)           { this.phone = phone; }
    public void setRegDate(LocalDate regDate)    { this.regDate = regDate; }

    public String getFullName() {
        return lastName + ", " + firstName + (midName == null ? "" : " " + midName);
    }
}