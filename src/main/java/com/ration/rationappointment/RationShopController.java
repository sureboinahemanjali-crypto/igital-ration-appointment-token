
package com.ration.rationappointment;

import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/shops")
@CrossOrigin(origins = "*")
public class RationShopController {

    private final RationShopRepository shopRepository;

    public RationShopController(RationShopRepository shopRepository) {
        this.shopRepository = shopRepository;
    }

    @PostMapping
    public RationShop addShop(@RequestBody RationShop shop) {
        return shopRepository.save(shop);
    }

    @GetMapping
    public List<RationShop> getAllShops() {
        return shopRepository.findAll();
    }

    @GetMapping("/{shopNumber}")
    public RationShop getShop(@PathVariable String shopNumber) {
        return shopRepository.findByShopNumber(shopNumber)
                .orElseThrow(() ->
                    new RuntimeException("Ration shop not found"));
    }
}
