package com.fulfilment.application.monolith.stores;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Objects;

/** One fulfilment link of a Store: this product is supplied by this warehouse. */
@Embeddable
public class StoreFulfilment {

    @Column(nullable = false)
    public Long productId;

    @Column(nullable = false)
    public String warehouseBusinessUnitCode;

    public StoreFulfilment() {}

    public StoreFulfilment(Long productId, String warehouseBusinessUnitCode) {
        this.productId = productId;
        this.warehouseBusinessUnitCode = warehouseBusinessUnitCode;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StoreFulfilment other)) return false;
        return Objects.equals(productId, other.productId)
                && Objects.equals(warehouseBusinessUnitCode, other.warehouseBusinessUnitCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, warehouseBusinessUnitCode);
    }
}