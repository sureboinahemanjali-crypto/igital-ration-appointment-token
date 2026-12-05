
package com.ration.rationappointment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface AppointmentRepository
        extends MongoRepository<Appointment, String> {

    // Check whether token already exists
    boolean existsByTokenNumber(String tokenNumber);

    // Check customer appointment by status
    boolean existsByRationCardNoAndStatus(
            String rationCardNo, String status);

    // Get customer's appointment history
    List<Appointment> findByRationCardNoOrderByAppointmentDateDesc(
            String rationCardNo);

    // Get appointments for a particular shop and date
    List<Appointment> findByShopNumberAndAppointmentDate(
            String shopNumber, String appointmentDate);

    // Get customer's missed appointments
    List<Appointment> findByRationCardNoAndStatus(
            String rationCardNo, String status);

    // Find customer's latest appointment
    Optional<Appointment> findTopByRationCardNoOrderByAppointmentDateDesc(
            String rationCardNo);

    // Count appointments for a shop on a date
    long countByShopNumberAndAppointmentDateAndStatusIn(
            String shopNumber,
            String appointmentDate,
            List<String> statuses);

    // Find all appointments with a particular status
    List<Appointment> findByStatus(String status);

    // Find booked appointments for automatic missed-appointment checking
    List<Appointment> findByStatusAndCollectionConfirmedFalse(
            String status);

    // Admin Dashboard Statistics

    long countBy();

    long countByStatus(String status);

    long countByStatusIn(List<String> statuses);
}
