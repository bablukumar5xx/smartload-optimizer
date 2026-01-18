package com.smartload.optimizer.service;

import com.smartload.optimizer.model.OptimizationRequest;
import com.smartload.optimizer.model.OptimizationResponse;
import com.smartload.optimizer.model.Order;
import com.smartload.optimizer.model.Truck;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class PerformanceTest {

    private final OptimizerService service = new OptimizerService();

    @Test
    public void testPerformanceWith22Orders() {
        Truck truck = new Truck("truck-perf", 45000, 3500);

        List<Order> orders = new ArrayList<>();
        Random rand = new Random(42); // specific seed for reproducibility

        for (int i = 0; i < 22; i++) {
            String id = "ord-" + i;
            long payout = 50000 + rand.nextInt(500000);
            int weight = 1000 + rand.nextInt(15000);
            int volume = 100 + rand.nextInt(800);
            
            // Random dates within a month window to create some conflicts but mostly compatible
            int startDay = 1 + rand.nextInt(20);
            LocalDate pickup = LocalDate.of(2025, 1, startDay);
            LocalDate delivery = LocalDate.of(2025, 1, startDay + 2 + rand.nextInt(5));
            boolean hazmat = rand.nextBoolean();
            
            orders.add(new Order(id, payout, weight, volume, "Origin", "Destination", pickup, delivery, hazmat));
        }

        OptimizationRequest request = new OptimizationRequest(truck, orders);

        long start = System.currentTimeMillis();
        OptimizationResponse response = service.optimize(request);
        long end = System.currentTimeMillis();
        
        long duration = end - start;
        System.out.println("Optimization took: " + duration + " ms");
        System.out.println("Selected Orders: " + response.selectedOrderIds().size());
        System.out.println("Total Payout: " + response.totalPayoutCents());

        // Requirement: < 2 seconds (usually < 800ms)
        Assertions.assertTrue(duration < 2000, "Optimization took too long: " + duration + "ms");
    }
}
