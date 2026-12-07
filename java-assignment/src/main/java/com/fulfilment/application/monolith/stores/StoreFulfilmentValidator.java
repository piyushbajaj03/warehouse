package com.fulfilment.application.monolith.stores;

import com.fulfilment.application.monolith.products.ProductRepository;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.ws.rs.WebApplicationException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toSet;

@ApplicationScoped
public class StoreFulfilmentValidator {

    public static final int MAX_WAREHOUSES_PER_PRODUCT_PER_STORE = 2;
    public static final int MAX_WAREHOUSES_PER_STORE = 3;
    public static final int MAX_PRODUCTS_PER_WAREHOUSE = 5;

    @Inject ProductRepository productRepository;
    @Inject WarehouseStore warehouseStore;
    @Inject EntityManager em;


    public void validate(Long storeId, List<StoreFulfilment> fulfilments) {
        var seen = new HashSet<StoreFulfilment>();
        for (var f : fulfilments) {
            if (f == null || f.productId == null
                    || f.warehouseBusinessUnitCode == null || f.warehouseBusinessUnitCode.isBlank()) {
                throw new WebApplicationException(
                        "Each fulfilment needs productId and warehouseBusinessUnitCode.", 422);
            }
            if (!seen.add(f)) {
                throw new WebApplicationException("Duplicate fulfilment: product " + f.productId
                        + " / warehouse " + f.warehouseBusinessUnitCode, 422);
            }
            if (productRepository.findById(f.productId) == null) {
                throw new WebApplicationException("Product with id " + f.productId + " not found", 404);
            }
            if (warehouseStore.findByBusinessUnitCode(f.warehouseBusinessUnitCode) == null) {
                throw new WebApplicationException(
                        "Warehouse " + f.warehouseBusinessUnitCode + " not found", 404);
            }
        }

        fulfilments.stream()
                .collect(groupingBy(f -> f.productId, mapping(f -> f.warehouseBusinessUnitCode, toSet())))
                .forEach((productId, warehouses) -> {
                    if (warehouses.size() > MAX_WAREHOUSES_PER_PRODUCT_PER_STORE) {
                        throw new WebApplicationException("Product " + productId + " can be fulfilled by max "
                                + MAX_WAREHOUSES_PER_PRODUCT_PER_STORE + " warehouses per store", 409);
                    }
                });

        // --- Constraint 2
        Set<String> storeWarehouses =
                fulfilments.stream().map(f -> f.warehouseBusinessUnitCode).collect(Collectors.toSet());
        if (storeWarehouses.size() > MAX_WAREHOUSES_PER_STORE) {
            throw new WebApplicationException("A store can be fulfilled by max "
                    + MAX_WAREHOUSES_PER_STORE + " warehouses", 409);
        }

        // --- Constraint 3:
        for (String warehouse : storeWarehouses) {
            Set<Long> products = new HashSet<>(em.createQuery(
                            "select distinct f.productId from Store s join s.fulfilments f"
                                    + " where f.warehouseBusinessUnitCode = :bu and s.id <> :storeId", Long.class)
                    .setParameter("bu", warehouse)
                    .setParameter("storeId", storeId == null ? -1L : storeId)   // other stores only
                    .getResultList());
            fulfilments.stream()
                    .filter(f -> warehouse.equals(f.warehouseBusinessUnitCode))
                    .forEach(f -> products.add(f.productId));                   // + this store's new list

            if (products.size() > MAX_PRODUCTS_PER_WAREHOUSE) {
                throw new WebApplicationException("Warehouse " + warehouse + " can store max "
                        + MAX_PRODUCTS_PER_WAREHOUSE + " product types", 409);
            }
        }
    }
}