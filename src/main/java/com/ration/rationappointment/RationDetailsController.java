
package com.ration.rationappointment;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ration-details")
@CrossOrigin(origins = "*")
public class RationDetailsController {

    private final RationSelectionRepository repository;

    public RationDetailsController(
            RationSelectionRepository repository) {
        this.repository = repository;
    }

    // Save or update ration quantities
    @PostMapping
    public ResponseEntity<?> saveSelection(
            @RequestBody RationSelection request) {

        if (request.getRationCardNo() == null
                || request.getRationCardNo().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Ration card number is required"));
        }

        Map<String, Integer> received = request.getQuantities();

        if (received == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Quantities are required"));
        }

        Map<String, Integer> quantities = new HashMap<>();
        String[] items = {"rice", "wheat", "sugar", "dal"};

        for (String item : items) {
            Integer quantity = received.getOrDefault(item, 0);

            if (quantity == null || quantity < 0 || quantity > 100) {
                return ResponseEntity.badRequest().body(
                        Map.of("message", "Invalid quantity: " + item));
            }

            quantities.put(item, quantity);
        }

        double total =
                quantities.get("rice") * 0.0
                + quantities.get("wheat") * 16.0
                + quantities.get("sugar") * 34.0
                + quantities.get("dal") * 67.0;

        RationSelection selection = repository
                .findByRationCardNo(request.getRationCardNo().trim())
                .orElseGet(RationSelection::new);

        selection.setRationCardNo(request.getRationCardNo().trim());
        selection.setQuantities(quantities);
        selection.setTotalAmount(total);
        selection.setUpdatedAt(LocalDateTime.now());

        RationSelection saved = repository.save(selection);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Ration selection saved successfully");
        response.put("rationCardNo", saved.getRationCardNo());
        response.put("quantities", saved.getQuantities());
        response.put("totalAmount", saved.getTotalAmount());
        response.put("updatedAt", saved.getUpdatedAt());

        return ResponseEntity.ok(response);
    }

    // Load saved ration quantities
    @GetMapping("/{rationCardNo}")
    public ResponseEntity<?> getSelection(
            @PathVariable String rationCardNo) {

        return repository.findByRationCardNo(rationCardNo)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message",
                                "No saved ration selection found")));
    }
}
