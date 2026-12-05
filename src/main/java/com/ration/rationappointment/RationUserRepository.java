
package com.ration.rationappointment;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface RationUserRepository
        extends MongoRepository<RationUser, String> {

    Optional<RationUser> findByRationCardNo(String rationCardNo);

    boolean existsByRationCardNo(String rationCardNo);

    // Admin Dashboard - Total Registered Users
    long countBy();

}
