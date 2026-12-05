
package com.ration.rationappointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.List;
import java.util.Locale;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MissedAppointmentScheduler {

    private final AppointmentRepository appointmentRepository;
    private final AppNotificationRepository notificationRepository;

    // Supports 9:00 am, 9:00 AM, 09:00 AM, 2:00 pm, etc.
    private static final DateTimeFormatter TIME_FORMAT =
            new DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .appendPattern("h:mm a")
                    .toFormatter(Locale.ENGLISH);

    public MissedAppointmentScheduler(
            AppointmentRepository appointmentRepository,
            AppNotificationRepository notificationRepository) {

        this.appointmentRepository = appointmentRepository;
        this.notificationRepository = notificationRepository;
    }

    // Check appointments every minute
    @Scheduled(fixedRate = 60000)
    public void checkMissedAppointments() {

        List<Appointment> appointments =
                appointmentRepository.findAll();

        LocalDateTime now = LocalDateTime.now();

        for (Appointment appointment : appointments) {

            try {

                // Only process active, uncollected appointments
                if (!"BOOKED".equalsIgnoreCase(appointment.getStatus())
                        || appointment.isCollectionConfirmed()) {
                    continue;
                }

                if (appointment.getAppointmentDate() == null
                        || appointment.getCollectionTime() == null) {
                    continue;
                }

                LocalDate appointmentDate =
                        LocalDate.parse(appointment.getAppointmentDate());

                LocalTime collectionTime =
                        LocalTime.parse(
                                appointment.getCollectionTime().trim(),
                                TIME_FORMAT);

                // Give 10 minutes after collection time
                LocalDateTime deadline =
                        LocalDateTime.of(appointmentDate, collectionTime)
                                .plusMinutes(10);

                if (!now.isAfter(deadline)) {
                    continue;
                }

                // Mark appointment as MISSED
                appointment.setStatus("MISSED");

                appointment.setMissedCount(
                        appointment.getMissedCount() + 1);

                // Three days from the actual appointment date
                LocalDate eligibleDate =
                        appointmentDate.plusDays(3);

                appointment.setNextEligibleDate(
                        eligibleDate.toString());

                appointmentRepository.save(appointment);

                // Send notification only once
                if (!appointment.isMissedNotificationSent()) {

                    AppNotification notification =
                            new AppNotification();

                    notification.setRationCardNo(
                            appointment.getRationCardNo());

                    notification.setPhone(
                            appointment.getPhone());

                    notification.setTokenNumber(
                            appointment.getTokenNumber());

                    notification.setShopNumber(
                            appointment.getShopNumber());

                    notification.setAppointmentDate(
                            appointment.getAppointmentDate());

                    notification.setType("MISSED_APPOINTMENT");

                    notification.setMessage(
                            "Your ration appointment with token "
                            + appointment.getTokenNumber()
                            + " was marked as MISSED because ration "
                            + "was not collected within 10 minutes "
                            + "after your collection time. "
                            + "You can book again from "
                            + eligibleDate + ".");

                    notification.setRead(false);

                    notification.setCreatedAt(LocalDateTime.now());

                    notificationRepository.save(notification);

                    appointment.setMissedNotificationSent(true);

                    appointmentRepository.save(appointment);

                    sendDemoSms(appointment);
                }

                System.out.println(
                        "MISSED appointment processed: "
                        + appointment.getTokenNumber()
                        + " | Eligible from: "
                        + eligibleDate);

            } catch (Exception e) {

                System.err.println(
                        "Could not check appointment "
                        + appointment.getTokenNumber()
                        + ": " + e.getMessage());
            }
        }
    }

    // SMS Demo Method
    private void sendDemoSms(Appointment appointment) {

        String phone = appointment.getPhone();

        String message =
                "Dear Customer, your ration appointment with token "
                + appointment.getTokenNumber()
                + " has been marked as MISSED. You can book again from "
                + appointment.getNextEligibleDate()
                + ". - Digital Ration Appointment";

        String maskedPhone = "Not available";

        if (phone != null && phone.length() >= 4) {

            maskedPhone = "XXXXXX"
                    + phone.substring(phone.length() - 4);
        }

        System.out.println("----------------------------------");
        System.out.println("SMS DEMO MODE");
        System.out.println("Actual SMS sent: NO");
        System.out.println("Recipient: " + maskedPhone);
        System.out.println("Message: " + message);
        System.out.println("----------------------------------");
    }
}
