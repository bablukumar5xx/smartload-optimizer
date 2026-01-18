package com.smartload.optimizer.service;

import com.smartload.optimizer.model.OptimizationRequest;
import com.smartload.optimizer.model.OptimizationResponse;
import com.smartload.optimizer.model.Order;
import com.smartload.optimizer.model.Truck;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;

public class OptimizerServiceTest {

    private final OptimizerService service = new OptimizerService();

    @Test
    public void testBasicOptimization() {
        Truck truck = new Truck("truck-1", 44000, 3000);

        Order o1 = createOrder("o1", 250000, 18000, 1200, "LA", "TX", "2025-12-05", "2025-12-09", false);
        Order o2 = createOrder("o2", 180000, 12000, 900, "LA", "TX", "2025-12-04", "2025-12-10", false);
        
        OptimizationRequest request = new OptimizationRequest(truck, Arrays.asList(o1, o2));

        OptimizationResponse response = service.optimize(request);

        Assertions.assertEquals(2, response.selectedOrderIds().size());
        Assertions.assertEquals(430000, response.totalPayoutCents());
    }

    @Test
    public void testWeightConstraint() {
        Truck truck = new Truck("truck-1", 20000, 3000);

        Order o1 = createOrder("o1", 1000, 15000, 100, "A", "B", "2025-01-01", "2025-01-02", false);
        Order o2 = createOrder("o2", 1000, 15000, 100, "A", "B", "2025-01-01", "2025-01-02", false);

        OptimizationRequest request = new OptimizationRequest(truck, Arrays.asList(o1, o2));

        OptimizationResponse response = service.optimize(request);

        // Can only pick one
        Assertions.assertEquals(1, response.selectedOrderIds().size());
    }
    
    @Test
    public void testHazmatIsolation() {
        Truck truck = new Truck("truck-1", 44000, 3000);
        
        Order normal = createOrder("normal", 100, 100, 100, "A", "B", "2025-01-01", "2025-01-02", false);
        Order hazmat = createOrder("hazmat", 200, 100, 100, "A", "B", "2025-01-01", "2025-01-02", true);
        
        OptimizationRequest request = new OptimizationRequest(truck, Arrays.asList(normal, hazmat));
        
        OptimizationResponse response = service.optimize(request);
        
        // Should pick hazmat because it pays more (200 vs 100), but CANNOT pick both
        Assertions.assertEquals(1, response.selectedOrderIds().size());
        Assertions.assertEquals("hazmat", response.selectedOrderIds().get(0));
    }

     @Test
    public void testTimeWindowConflict() {
        Truck truck = new Truck("truck-1", 44000, 3000);

        // o1: Pickup 5, Deliver 6
        Order o1 = createOrder("o1", 100, 100, 100, "A", "B", "2025-01-05", "2025-01-06", false);
        // o2: Pickup 7, Deliver 8
        // Conflict logic: max(pickup) <= min(delivery)
        // max(5, 7)=7, min(6, 8)=6 -> 7 > 6 conflict
        Order o2 = createOrder("o2", 100, 100, 100, "A", "B", "2025-01-07", "2025-01-08", false);

        OptimizationRequest request = new OptimizationRequest(truck, Arrays.asList(o1, o2));

        OptimizationResponse response = service.optimize(request);
        
        // Should only pick one
        Assertions.assertEquals(1, response.selectedOrderIds().size());
    }


    private Order createOrder(String id, long payout, int weight, int volume, String origin, String dest, String pickup, String delivery, boolean isHazmat) {
        return new Order(
            id,
            payout,
            weight,
            volume,
            origin,
            dest,
            LocalDate.parse(pickup),
            LocalDate.parse(delivery),
            isHazmat
        );
    }
}
