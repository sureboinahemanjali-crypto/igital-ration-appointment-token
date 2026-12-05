
package com.ration.rationappointment;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface AppNotificationRepository
        extends MongoRepository<AppNotification, String> {

    List<AppNotification>
    findByRationCardNoOrderByCreatedAtDesc(String rationCardNo);

    long countByRationCardNoAndReadFalse(String rationCardNo);

    boolean existsByTokenNumberAndType(
            String tokenNumber, String type);
}
