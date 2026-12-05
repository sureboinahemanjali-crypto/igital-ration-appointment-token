
package com.ration.rationappointment;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface RationSelectionRepository
        extends MongoRepository<RationSelection, String> {

    Optional<RationSelection> findByRationCardNo(String rationCardNo);
}
