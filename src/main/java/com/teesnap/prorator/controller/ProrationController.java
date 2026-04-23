package com.teesnap.prorator.controller;

import com.teesnap.prorator.dto.ProrationRequest;
import com.teesnap.prorator.dto.ProrationResponse;
import com.teesnap.prorator.service.ProrationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller that exposes the subscription proration API.
 *
 * <h3>Endpoints</h3>
 * <table>
 *   <tr><th>Method</th><th>Path</th><th>Description</th></tr>
 *   <tr><td>POST</td><td>/api/prorate</td><td>Calculate prorated billing</td></tr>
 * </table>
 *
 * @author Teesnap Development
 * @version 2.0.0
 */
@RestController
@RequestMapping(path = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
@CrossOrigin(origins = "*", maxAge = 3600)
public class ProrationController {

    private static final Logger log = LoggerFactory.getLogger(ProrationController.class);

    private final ProrationService prorationService;

    /**
     * Constructs the controller with the required service dependency.
     *
     * @param prorationService the proration calculation service
     */
    public ProrationController(ProrationService prorationService) {
        this.prorationService = prorationService;
    }

    /**
     * Calculates the prorated billing for a mid-cycle plan change.
     *
     * <h4>Example Request</h4>
     * <pre>
     * POST /api/prorate
     * Content-Type: application/json
     *
     * {
     *   "oldPlanPrice": 10.00,
     *   "newPlanPrice": 30.00,
     *   "totalDaysInCycle": 30,
     *   "dayOfChange": 15
     * }
     * </pre>
     *
     * <h4>Example Response (200 OK)</h4>
     * <pre>
     * {
     *   "credit": 5.00,
     *   "charge": 15.00,
     *   "netCharge": 10.00,
     *   "remainingDays": 15,
     *   "changeType": "UPGRADE",
     *   "message": "Plan upgrade: ..."
     * }
     * </pre>
     *
     * @param request the validated proration request body
     * @return 200 OK with the proration breakdown
     */
    @PostMapping(path = "/prorate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ProrationResponse> calculateProration(
            @Valid @RequestBody ProrationRequest request) {
        log.debug("Received proration request — {}", request);
        ProrationResponse response = prorationService.calculateProration(request);
        log.debug("Returning proration response — {}", response);
        return ResponseEntity.ok(response);
    }
}
