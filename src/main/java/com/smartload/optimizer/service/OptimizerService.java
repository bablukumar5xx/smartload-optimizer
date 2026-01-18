package com.smartload.optimizer.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.smartload.optimizer.model.OptimizationRequest;
import com.smartload.optimizer.model.OptimizationResponse;
import com.smartload.optimizer.model.Order;
import com.smartload.optimizer.model.Truck;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OptimizerService {

    // Cache optimization results for 10 minutes
    private final Cache<Integer, OptimizationResponse> responseCache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(10))
            .maximumSize(1000)
            .build();

    public OptimizationResponse optimize(OptimizationRequest request) {
        // Check cache first
        int requestHash = request.hashCode(); // Note: Lombok @Data provides hashCode based on fields
        OptimizationResponse cachedResponse = responseCache.getIfPresent(requestHash);
        if (cachedResponse != null) {
            return cachedResponse;
        }

        Truck truck = request.truck();
        List<Order> orders = request.orders();

        if (orders == null || orders.isEmpty() || truck == null) {
            return buildEmptyResponse(truck != null ? truck.id() : "unknown");
        }

        // Divide and conquer: orders with different routes or hazmat status can never run together.
        // We can solve each group independently to drastically reduce the search space.
        Map<String, List<Order>> groupedOrders = orders.stream()
                .collect(Collectors.groupingBy(o -> o.origin() + "|" + o.destination() + "|" + o.isHazmat()));

        OptimizationResponse bestGlobalResponse = buildEmptyResponse(truck.id());

        for (List<Order> group : groupedOrders.values()) {
            OptimizationResponse groupResult = solveForGroup(truck, group);
            if (groupResult.totalPayoutCents() > bestGlobalResponse.totalPayoutCents()) {
                bestGlobalResponse = groupResult;
            }
        }

        responseCache.put(requestHash, bestGlobalResponse);
        return bestGlobalResponse;
    }

    private OptimizationResponse solveForGroup(Truck truck, List<Order> orders) {
        // Heuristic: processing high-value orders first helps us find a strong baseline early.
        // This makes the branch-and-bound pruning much more effective later on.
        orders.sort((a, b) -> Long.compare(b.payoutCents(), a.payoutCents()));

        SearchState bestState = new SearchState();
        SearchState currentState = new SearchState();
        
        currentState.minDelivery = LocalDate.MAX;
        currentState.maxPickup = LocalDate.MIN;

        backtrack(0, orders, truck, currentState, bestState);

        return buildResponseFromState(truck, bestState);
    }

    private void backtrack(int index, List<Order> orders, Truck truck, SearchState current, SearchState best) {
        if (index == orders.size()) {
            if (current.payout > best.payout) {
                best.copyFrom(current);
            }
            return;
        }

        // Branch & Bound: If even taking ALL remaining orders wouldn't beat our current best,
        // there's no point continuing down this path. Abort.
        long remainingPotential = 0;
        for (int i = index; i < orders.size(); i++) {
            remainingPotential += orders.get(i).payoutCents();
        }
        if (current.payout + remainingPotential <= best.payout) {
            return;
        }

        Order order = orders.get(index);

        if (canInclude(order, truck, current)) {
            current.selectedOrders.add(order);
            current.payout += order.payoutCents();
            current.weight += order.weightLbs();
            current.volume += order.volumeCuft();
            
            LocalDate prevMinDelivery = current.minDelivery;
            LocalDate prevMaxPickup = current.maxPickup;
            
            // Tighten the time window. We need an overlap between all pickup/delivery windows.
            current.maxPickup = order.pickupDate().isAfter(current.maxPickup) ? order.pickupDate() : current.maxPickup;
            current.minDelivery = order.deliveryDate().isBefore(current.minDelivery) ? order.deliveryDate() : current.minDelivery;

            backtrack(index + 1, orders, truck, current, best);

            current.selectedOrders.remove(current.selectedOrders.size() - 1);
            current.payout -= order.payoutCents();
            current.weight -= order.weightLbs();
            current.volume -= order.volumeCuft();
            current.minDelivery = prevMinDelivery;
            current.maxPickup = prevMaxPickup;
        }

        backtrack(index + 1, orders, truck, current, best);
    }

    private boolean canInclude(Order order, Truck truck, SearchState current) {
        if (current.weight + order.weightLbs() > truck.maxWeightLbs()) return false;
        if (current.volume + order.volumeCuft() > truck.maxVolumeCuft()) return false;
        
        // For the time window to be valid, the latest pickup must still happen before (or on)
        // the earliest delivery date across the entire load.
        LocalDate newMaxPickup = order.pickupDate().isAfter(current.maxPickup) ? order.pickupDate() : current.maxPickup;
        LocalDate newMinDelivery = order.deliveryDate().isBefore(current.minDelivery) ? order.deliveryDate() : current.minDelivery;
        
        return !newMaxPickup.isAfter(newMinDelivery);
    }

    private OptimizationResponse buildEmptyResponse(String truckId) {
        return OptimizationResponse.builder()
                .truckId(truckId)
                .selectedOrderIds(Collections.emptyList())
                .totalPayoutCents(0)
                .totalWeightLbs(0)
                .totalVolumeCuft(0)
                .utilizationWeightPercent(0.0)
                .utilizationVolumePercent(0.0)
                .build();
    }

    private OptimizationResponse buildResponseFromState(Truck truck, SearchState state) {
        List<String> orderIds = state.selectedOrders.stream()
                .map(Order::id)
                .collect(Collectors.toList());
        
        double weightUtil = truck.maxWeightLbs() > 0 
                ? (double) state.weight / truck.maxWeightLbs() * 100 
                : 0.0;
        
        double volumeUtil = truck.maxVolumeCuft() > 0 
                ? (double) state.volume / truck.maxVolumeCuft() * 100 
                : 0.0;

        // Round to 2 decimal places
        weightUtil = Math.round(weightUtil * 100.0) / 100.0;
        volumeUtil = Math.round(volumeUtil * 100.0) / 100.0;

        return OptimizationResponse.builder()
                .truckId(truck.id())
                .selectedOrderIds(orderIds)
                .totalPayoutCents(state.payout)
                .totalWeightLbs(state.weight)
                .totalVolumeCuft(state.volume)
                .utilizationWeightPercent(weightUtil)
                .utilizationVolumePercent(volumeUtil)
                .build();
    }
    
    // Internal helper class for recursion state
    private static class SearchState {
        List<Order> selectedOrders = new ArrayList<>();
        long payout = 0;
        int weight = 0;
        int volume = 0;
        LocalDate maxPickup = LocalDate.MIN;
        LocalDate minDelivery = LocalDate.MAX;

        void copyFrom(SearchState other) {
            this.selectedOrders = new ArrayList<>(other.selectedOrders);
            this.payout = other.payout;
            this.weight = other.weight;
            this.volume = other.volume;
            this.maxPickup = other.maxPickup;
            this.minDelivery = other.minDelivery;
        }
    }
}
