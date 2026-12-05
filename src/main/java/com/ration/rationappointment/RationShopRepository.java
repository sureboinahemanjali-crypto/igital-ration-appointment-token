
package com.ration.rationappointment;

import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RationShopRepository extends MongoRepository<RationShop, String> {

    Optional<RationShop> findByShopNumber(String shopNumber);
}
