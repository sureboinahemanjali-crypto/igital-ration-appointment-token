
package com.ration.rationappointment;

import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "appointments")
public class Appointment {

    @Id
    private String id;

    private String rationCardNo;
    private String phone;
    private String shopNumber;
    private String appointmentDate;
    private String timeSlot;
    private List<String> items;
    private double totalAmount;
    private String tokenNumber;
    private String status;
    private String collectionTime;

    private boolean firstReminderSent = false;
    private boolean secondReminderSent = false;
    private boolean collectionConfirmed = false;
    private boolean missedNotificationSent = false;

    private int missedCount = 0;
    private String nextEligibleDate;

    public Appointment() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRationCardNo() {
        return rationCardNo;
    }

    public void setRationCardNo(String rationCardNo) {
        this.rationCardNo = rationCardNo;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getShopNumber() {
        return shopNumber;
    }

    public void setShopNumber(String shopNumber) {
        this.shopNumber = shopNumber;
    }

    public String getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(String appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public String getTimeSlot() {
        return timeSlot;
    }

    public void setTimeSlot(String timeSlot) {
        this.timeSlot = timeSlot;
    }

    public List<String> getItems() {
        return items;
    }

    public void setItems(List<String> items) {
        this.items = items;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public void setTokenNumber(String tokenNumber) {
        this.tokenNumber = tokenNumber;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCollectionTime() {
        return collectionTime;
    }

    public void setCollectionTime(String collectionTime) {
        this.collectionTime = collectionTime;
    }

    public boolean isFirstReminderSent() {
        return firstReminderSent;
    }

    public void setFirstReminderSent(boolean firstReminderSent) {
        this.firstReminderSent = firstReminderSent;
    }

    public boolean isSecondReminderSent() {
        return secondReminderSent;
    }

    public void setSecondReminderSent(boolean secondReminderSent) {
        this.secondReminderSent = secondReminderSent;
    }

    public boolean isCollectionConfirmed() {
        return collectionConfirmed;
    }

    public void setCollectionConfirmed(boolean collectionConfirmed) {
        this.collectionConfirmed = collectionConfirmed;
    }

    public boolean isMissedNotificationSent() {
        return missedNotificationSent;
    }

    public void setMissedNotificationSent(boolean missedNotificationSent) {
        this.missedNotificationSent = missedNotificationSent;
    }

    public int getMissedCount() {
        return missedCount;
    }

    public void setMissedCount(int missedCount) {
        this.missedCount = missedCount;
    }

    public String getNextEligibleDate() {
        return nextEligibleDate;
    }

    public void setNextEligibleDate(String nextEligibleDate) {
        this.nextEligibleDate = nextEligibleDate;
    }
}
