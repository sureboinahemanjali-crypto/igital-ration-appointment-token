
package com.ration.rationappointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/appointments")
@CrossOrigin(origins = "*")
public class AppointmentController {

    private final AppointmentRepository repository;
    private final AppNotificationRepository notificationRepository;

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    public AppointmentController(
            AppointmentRepository repository,
            AppNotificationRepository notificationRepository) {

        this.repository = repository;
        this.notificationRepository = notificationRepository;
    }

    // BOOK APPOINTMENT
    @PostMapping
    public ResponseEntity<?> createAppointment(
            @RequestBody Map<String, Object> request) {

        String rationCardNo = value(request, "rationCardNo");
        String appointmentDate = value(request, "appointmentDate");
        String timeSlot = value(request, "timeSlot");
        String shopNumber = value(request, "shopNumber");
        String phone = value(request, "phone");

        Object itemsObject = request.get("items");

        if (rationCardNo.isBlank()
                || appointmentDate.isBlank()
                || timeSlot.isBlank()
                || itemsObject == null) {

            return error(HttpStatus.BAD_REQUEST,
                    "Please provide ration card number, date, slot and items.");
        }

        if (shopNumber.isBlank()) {
            shopNumber = "102";
        }

        LocalDate selectedDate;

        try {
            selectedDate = LocalDate.parse(appointmentDate);

            if (selectedDate.isBefore(LocalDate.now())) {
                return error(HttpStatus.BAD_REQUEST,
                        "Please select today or a future date.");
            }

        } catch (Exception e) {
            return error(HttpStatus.BAD_REQUEST,
                    "Invalid appointment date. Use yyyy-MM-dd.");
        }

        String normalizedSlot = normalizeSlot(timeSlot);

        if (normalizedSlot == null) {
            return error(HttpStatus.BAD_REQUEST,
                    "Select 09:00 AM - 12:00 PM or 02:00 PM - 07:00 PM.");
        }

        // CHECK PREVIOUS APPOINTMENTS AND MISSED APPOINTMENT RESTRICTION
        List<Appointment> previousAppointments =
                repository.findByRationCardNoOrderByAppointmentDateDesc(
                        rationCardNo);

        LocalDate today = LocalDate.now();

        for (Appointment previous : previousAppointments) {

            String status = previous.getStatus();

            // Automatically mark past BOOKED appointments as MISSED
            if ("BOOKED".equalsIgnoreCase(status)) {

                try {
                    LocalDate oldDate =
                            LocalDate.parse(previous.getAppointmentDate());

                    if (oldDate.isBefore(today)) {

                        previous.setStatus("MISSED");
                        previous.setCollectionConfirmed(false);

                        previous.setMissedCount(
                                previous.getMissedCount() + 1);

                        previous.setNextEligibleDate(
                                oldDate.plusDays(3).toString());

                        repository.save(previous);
                    }

                } catch (Exception e) {
                    System.err.println(
                            "Unable to process old appointment: "
                            + previous.getTokenNumber());
                }
            }

            // Apply 3-day restriction after a missed appointment
            if ("MISSED".equalsIgnoreCase(previous.getStatus())) {

                String eligibleDateText =
                        previous.getNextEligibleDate();

                if (eligibleDateText != null
                        && !eligibleDateText.isBlank()) {

                    try {
                        LocalDate eligibleDate =
                                LocalDate.parse(eligibleDateText);

                        if (today.isBefore(eligibleDate)) {

                            return error(HttpStatus.CONFLICT,
                                    "Your previous appointment was missed. "
                                    + "You cannot book another appointment for 3 days. "
                                    + "You can book again from "
                                    + eligibleDate + ".");
                        }

                    } catch (Exception e) {
                        System.err.println(
                                "Invalid next eligible date: "
                                + eligibleDateText);
                    }
                }
            }
        }

        // BLOCK ONLY IF A BOOKED APPOINTMENT EXISTS TODAY OR IN FUTURE
        for (Appointment previous : previousAppointments) {

            if ("BOOKED".equalsIgnoreCase(previous.getStatus())) {

                try {
                    LocalDate existingDate =
                            LocalDate.parse(previous.getAppointmentDate());

                    if (!existingDate.isBefore(today)) {

                        return error(HttpStatus.CONFLICT,
                                "You already have an active appointment. "
                                + "Please complete that appointment before booking another one.");
                    }

                } catch (Exception e) {
                    System.err.println(
                            "Invalid appointment date: "
                            + previous.getAppointmentDate());
                }
            }
        }

        List<String> items = normalizeItems(itemsObject);

        if (items.isEmpty()) {
            return error(HttpStatus.BAD_REQUEST,
                    "Select at least one ration item.");
        }

        double totalAmount = calculateAmount(items);

        if (totalAmount < 0) {
            return error(HttpStatus.BAD_REQUEST,
                    "Invalid item quantity or item format.");
        }

        /*
         * DAILY SHOP LIMIT:
         * Count every appointment already created for this shop and date.
         * BOOKED, COMPLETED and MISSED appointments all count.
         * Other shops and other dates are counted separately.
         */
        List<Appointment> dailyAppointments =
                repository.findByShopNumberAndAppointmentDate(
                        shopNumber, appointmentDate);

        if (dailyAppointments.size() >= 30) {
            return error(HttpStatus.CONFLICT,
                    "Slots are full for the selected ration shop on this date. "
                    + "Please select another ration shop or another date.");
        }

        // Allocate next available 20-minute collection time
        String collectionTime = findAvailableCollectionTime(
                shopNumber, appointmentDate, normalizedSlot);

        if (collectionTime == null) {
            return error(HttpStatus.CONFLICT,
                    "No collection times are available in this slot. "
                    + "Please select the other slot.");
        }

        // Sequential token for the same shop and date
        String tokenNumber = generateToken(shopNumber, appointmentDate);

        Appointment appointment = new Appointment();

        appointment.setRationCardNo(rationCardNo);
        appointment.setAppointmentDate(appointmentDate);
        appointment.setTimeSlot(normalizedSlot);
        appointment.setShopNumber(shopNumber);
        appointment.setPhone(phone);
        appointment.setItems(items);
        appointment.setTotalAmount(totalAmount);
        appointment.setTokenNumber(tokenNumber);
        appointment.setStatus("BOOKED");
        appointment.setCollectionConfirmed(false);
        appointment.setMissedNotificationSent(false);
        appointment.setCollectionTime(collectionTime);

        Appointment saved = repository.save(appointment);

        Map<String, Object> response = new HashMap<>();

        response.put("message", "Appointment booked successfully.");
        response.put("rationCardNo", saved.getRationCardNo());
        response.put("tokenNumber", saved.getTokenNumber());
        response.put("appointmentDate", saved.getAppointmentDate());
        response.put("timeSlot", saved.getTimeSlot());
        response.put("shopNumber", saved.getShopNumber());
        response.put("items", saved.getItems());
        response.put("totalAmount", saved.getTotalAmount());
        response.put("status", saved.getStatus());
        response.put("collectionTime", saved.getCollectionTime());

        return ResponseEntity.ok(response);
    }

    // FIRST AVAILABLE 20-MINUTE COLLECTION TIME
    private String findAvailableCollectionTime(
            String shopNumber, String date, String slot) {

        List<LocalTime> candidates = new ArrayList<>();

        if ("09:00 AM - 12:00 PM".equals(slot)) {

            for (int i = 0; i < 9; i++) {
                candidates.add(
                        LocalTime.of(9, 0).plusMinutes(20L * i));
            }

        } else if ("02:00 PM - 07:00 PM".equals(slot)) {

            for (int i = 0; i < 15; i++) {
                candidates.add(
                        LocalTime.of(14, 0).plusMinutes(20L * i));
            }

        } else {
            return null;
        }

        List<Appointment> existingAppointments =
                repository.findByShopNumberAndAppointmentDate(
                        shopNumber, date);

        for (LocalTime candidate : candidates) {

            String formattedTime = candidate.format(TIME_FORMAT);
            boolean occupied = false;

            for (Appointment existing : existingAppointments) {

                if (existing.getCollectionTime() == null
                        || existing.getStatus() == null) {
                    continue;
                }

                boolean activeStatus =
                        "BOOKED".equalsIgnoreCase(existing.getStatus())
                        || "COMPLETED".equalsIgnoreCase(existing.getStatus());

                boolean sameTime = formattedTime.equalsIgnoreCase(
                        existing.getCollectionTime().trim());

                if (activeStatus && sameTime) {
                    occupied = true;
                    break;
                }
            }

            if (!occupied) {
                return formattedTime;
            }
        }

        return null;
    }

    // SEQUENTIAL TOKEN: RAT-yyyyMMdd-shop-001
    private String generateToken(String shopNumber, String date) {

        String datePart = date.replace("-", "");

        List<Appointment> existingAppointments =
                repository.findByShopNumberAndAppointmentDate(
                        shopNumber, date);

        int nextNumber = existingAppointments.size() + 1;
        String token;

        do {
            token = "RAT-" + datePart + "-" + shopNumber + "-"
                    + String.format("%03d", nextNumber);

            nextNumber++;

        } while (repository.existsByTokenNumber(token));

        return token;
    }

    // BOOKING HISTORY
    @GetMapping("/history")
    public ResponseEntity<?> getHistory(
            @RequestParam(required = false) String rationCardNo) {

        if (rationCardNo == null || rationCardNo.isBlank()) {
            return error(HttpStatus.BAD_REQUEST,
                    "Ration card number is required.");
        }

        return ResponseEntity.ok(
                repository.findByRationCardNoOrderByAppointmentDateDesc(
                        rationCardNo.trim()));
    }

    @GetMapping("/history/{rationCardNo}")
    public ResponseEntity<?> getHistoryByCard(
            @PathVariable String rationCardNo) {

        if (rationCardNo.isBlank()) {
            return error(HttpStatus.BAD_REQUEST,
                    "Ration card number is required.");
        }

        return ResponseEntity.ok(
                repository.findByRationCardNoOrderByAppointmentDateDesc(
                        rationCardNo.trim()));
    }

    // TOKEN DETAILS
    @GetMapping("/token/{tokenNumber}")
    public ResponseEntity<?> getToken(
            @PathVariable String tokenNumber) {

        return repository.findAll().stream()
                .filter(a -> tokenNumber.equals(a.getTokenNumber()))
                .findFirst()
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> error(
                        HttpStatus.NOT_FOUND, "Token not found."));
    }

    // ADMIN: CONFIRM COLLECTION OR MARK AS MISSED
    @PostMapping("/admin/confirm-collection")
    public ResponseEntity<?> confirmCollection(
            @RequestBody Map<String, Object> request) {

        String tokenNumber = value(request, "tokenNumber");
        Object collectedObject = request.get("collected");

        if (tokenNumber.isBlank() || collectedObject == null) {
            return error(HttpStatus.BAD_REQUEST,
                    "Token number and collected value are required.");
        }

        if (!(collectedObject instanceof Boolean)) {
            return error(HttpStatus.BAD_REQUEST,
                    "Collected must be true or false.");
        }

        boolean collected = (Boolean) collectedObject;

        Appointment appointment = repository.findAll().stream()
                .filter(a -> tokenNumber.equals(a.getTokenNumber()))
                .findFirst()
                .orElse(null);

        if (appointment == null) {
            return error(HttpStatus.NOT_FOUND, "Token not found.");
        }

        if (!"BOOKED".equalsIgnoreCase(appointment.getStatus())) {
            return error(HttpStatus.CONFLICT,
                    "This appointment has already been processed.");
        }

        appointment.setCollectionConfirmed(collected);

        if (collected) {

            appointment.setStatus("COMPLETED");
            repository.save(appointment);

            Map<String, Object> response = new HashMap<>();

            response.put("message", "Ration collection confirmed.");
            response.put("tokenNumber", tokenNumber);
            response.put("status", "COMPLETED");

            return ResponseEntity.ok(response);
        }

        appointment.setStatus("MISSED");
        appointment.setMissedCount(appointment.getMissedCount() + 1);

        appointment.setNextEligibleDate(
                LocalDate.now().plusDays(3).toString());

        repository.save(appointment);

        if (!appointment.isMissedNotificationSent()) {

            AppNotification notification = new AppNotification();

            notification.setRationCardNo(appointment.getRationCardNo());
            notification.setPhone(appointment.getPhone());
            notification.setTokenNumber(appointment.getTokenNumber());
            notification.setShopNumber(appointment.getShopNumber());

            notification.setAppointmentDate(
                    appointment.getAppointmentDate());

            notification.setType("MISSED_APPOINTMENT");

            notification.setMessage(
                    "Your ration appointment "
                    + appointment.getTokenNumber()
                    + " was marked as missed. You cannot book for 3 days. "
                    + "You can book again from "
                    + appointment.getNextEligibleDate() + ".");

            notification.setRead(false);
            notification.setCreatedAt(LocalDateTime.now());

            notificationRepository.save(notification);

            appointment.setMissedNotificationSent(true);
            repository.save(appointment);
        }

        Map<String, Object> response = new HashMap<>();

        response.put("message",
                "Appointment marked as missed. Notification saved.");

        response.put("tokenNumber", tokenNumber);
        response.put("status", "MISSED");

        response.put("nextEligibleDate",
                appointment.getNextEligibleDate());

        return ResponseEntity.ok(response);
    }

    // BENEFICIARY NOTIFICATIONS
    @GetMapping("/notifications/{rationCardNo}")
    public ResponseEntity<?> getNotifications(
            @PathVariable String rationCardNo) {

        return ResponseEntity.ok(
                notificationRepository
                        .findByRationCardNoOrderByCreatedAtDesc(
                                rationCardNo));
    }

    // UNREAD NOTIFICATION COUNT
    @GetMapping("/notifications/{rationCardNo}/unread-count")
    public ResponseEntity<?> getUnreadCount(
            @PathVariable String rationCardNo) {

        Map<String, Object> response = new HashMap<>();

        response.put("unreadCount",
                notificationRepository
                        .countByRationCardNoAndReadFalse(rationCardNo));

        return ResponseEntity.ok(response);
    }

    // MARK NOTIFICATION AS READ
    @PostMapping("/notifications/{notificationId}/read")
    public ResponseEntity<?> markNotificationRead(
            @PathVariable String notificationId) {

        AppNotification notification =
                notificationRepository.findById(notificationId)
                        .orElse(null);

        if (notification == null) {
            return error(HttpStatus.NOT_FOUND,
                    "Notification not found.");
        }

        notification.setRead(true);
        notificationRepository.save(notification);

        return ResponseEntity.ok(
                Map.of("message", "Notification marked as read."));
    }

    // NORMALIZE TIME SLOT
    private String normalizeSlot(String slot) {

        String value = slot.trim()
                .replaceAll("\\s+", " ")
                .toUpperCase(Locale.ROOT);

        if (value.equals("09:00 AM - 12:00 PM")
                || value.equals("9 AM - 12 PM")
                || value.equals("09 AM - 12 PM")) {

            return "09:00 AM - 12:00 PM";
        }

        if (value.equals("02:00 PM - 07:00 PM")
                || value.equals("2 PM - 7 PM")
                || value.equals("02 PM - 07 PM")) {

            return "02:00 PM - 07:00 PM";
        }

        return null;
    }

    // NORMALIZE ITEMS
    private List<String> normalizeItems(Object object) {

        List<String> result = new ArrayList<>();

        if (object instanceof List<?>) {

            for (Object item : (List<?>) object) {

                if (item != null && !item.toString().isBlank()) {
                    result.add(item.toString().trim());
                }
            }

        } else if (object instanceof String) {

            String itemText = ((String) object).trim();

            if (!itemText.isBlank()) {
                result.add(itemText);
            }
        }

        return result;
    }

    // CALCULATE TOTAL AMOUNT
    private double calculateAmount(List<String> items) {

        double total = 0;
        boolean foundItem = false;

        Pattern numberPattern =
                Pattern.compile("\\d+(?:\\.\\d+)?");

        for (String item : items) {

            if (item == null || item.isBlank()) {
                continue;
            }

            String lower = item.toLowerCase(Locale.ROOT);
            double price;

            if (lower.contains("rice")) {
                price = 0;

            } else if (lower.contains("wheat")) {
                price = 16;

            } else if (lower.contains("sugar")) {
                price = 34;

            } else if (lower.contains("dal")) {
                price = 67;

            } else {
                return -1;
            }

            Matcher matcher = numberPattern.matcher(item);
            double quantity = -1;

            while (matcher.find()) {
                quantity = Double.parseDouble(matcher.group());
            }

            if (quantity == 0) {
                continue;
            }

            if (quantity < 0) {
                return -1;
            }

            foundItem = true;
            total += quantity * price;
        }

        return foundItem ? total : -1;
    }

    // GET STRING VALUE FROM REQUEST
    private String value(Map<String, Object> request, String key) {

        Object value = request.get(key);

        return value == null ? "" : value.toString().trim();
    }

    // ERROR RESPONSE
    private ResponseEntity<?> error(
            HttpStatus status, String message) {

        Map<String, Object> response = new HashMap<>();

        response.put("message", message);

        return ResponseEntity.status(status).body(response);
    }
}
