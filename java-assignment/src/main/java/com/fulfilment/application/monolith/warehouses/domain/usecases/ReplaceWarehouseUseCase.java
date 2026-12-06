package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@ApplicationScoped
public class ReplaceWarehouseUseCase implements ReplaceWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;
  public ReplaceWarehouseUseCase(WarehouseStore warehouseStore, LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
      this.locationResolver = locationResolver;
  }

  @Override
  public void replace(Warehouse newWarehouse) {
    // TODO implement this method
    if(newWarehouse.businessUnitCode==null||newWarehouse.location==null||newWarehouse.capacity==null||newWarehouse.stock==null){
      throw new IllegalArgumentException("mandatory field required");
    }

    Warehouse current = warehouseStore.findByBusinessUnitCode(newWarehouse.businessUnitCode);
    if(current==null){
      throw new NoSuchElementException("Warehouse not found"+newWarehouse.businessUnitCode);
    }
    Location location = locationResolver.resolveByIdentifier(newWarehouse.location);
    if(location == null){
      throw new IllegalArgumentException("Location " + newWarehouse.location + " is not valid");
    }

    List<Warehouse> atLocation = warehouseStore.getAll().stream().filter(w->location.identification.equals(w.location)).filter(w->!w.businessUnitCode.equals(current.businessUnitCode)).toList();

    if(atLocation.size()>=location.maxNumberOfWarehouses){
      throw new IllegalArgumentException("Maximum number of warehouses"+location.identification);
    }

    int usedCapacity= atLocation.stream().mapToInt(w->w.capacity).sum();
    if(usedCapacity+ newWarehouse.capacity>location.maxCapacity){
      throw new IllegalArgumentException("Capacity execeeded "+location.identification);
    }

    if(newWarehouse.capacity<current.stock){
      throw new IllegalArgumentException(
              "New warehouse capacity cannot accommodate stock of the replaced warehouse");
    }

    if (!newWarehouse.stock.equals(current.stock)) {
      throw new IllegalArgumentException(
              "Stock must match stock of replaced warehouse(" + current.stock + ")");
    }

    LocalDateTime now = LocalDateTime.now();
    current.archivedAt=now;
    warehouseStore.update(current);

    newWarehouse.createdAt=now;
    newWarehouse.archivedAt=null;
    warehouseStore.create(newWarehouse);


  }
}
