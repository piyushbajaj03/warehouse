package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;

@ApplicationScoped
public class ArchiveWarehouseUseCase implements ArchiveWarehouseOperation {

  private final WarehouseStore warehouseStore;

  public ArchiveWarehouseUseCase(WarehouseStore warehouseStore) {
    this.warehouseStore = warehouseStore;
  }

  @Override
  public void archive(Warehouse warehouse) {
    // TODO implement this method
    Warehouse current = warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode);
    if (current == null) {
      throw new NoSuchElementException("warehouse" + warehouse.businessUnitCode+" not found");
    }
    current.archivedAt = LocalDateTime.now();
    warehouseStore.update(current);
  }
}
