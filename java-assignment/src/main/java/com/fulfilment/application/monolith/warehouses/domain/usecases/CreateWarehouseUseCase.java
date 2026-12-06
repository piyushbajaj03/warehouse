package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
public class CreateWarehouseUseCase implements CreateWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;

  public CreateWarehouseUseCase(WarehouseStore warehouseStore, LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
      this.locationResolver = locationResolver;
  }

  @Override
  public void create(Warehouse warehouse) {
    // TODO implement this method
    if(warehouse.businessUnitCode==null||warehouse.location==null||warehouse.capacity==null||warehouse.stock==null){
      throw new IllegalArgumentException("mandatory field required");
    }

    if (warehouse.capacity<=0 || warehouse.stock<0) {
      throw new IllegalArgumentException("Capacity must be greater 0 and stock must be greater then 0");
    }

    if(warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode)!=null) {
      throw new IllegalArgumentException("Business unit " + warehouse.businessUnitCode + " already exists");

    }

    Location location = locationResolver.resolveByIdentifier(warehouse.location);
    if(location==null){
      throw new IllegalArgumentException("Location"+warehouse.location+"is not valid");
    }
    List<Warehouse> atLocation = warehouseStore.getAll().stream().filter(w->location.identification.equals(w.location)).toList();

    if(atLocation.size()>=location.maxNumberOfWarehouses){
      throw new IllegalArgumentException("Maximum number of warehouses"+location.identification);
    }

    int usedCapacity= atLocation.stream().mapToInt(w->w.capacity).sum();
    if(usedCapacity+warehouse.capacity>location.maxCapacity){
      throw new IllegalArgumentException("Capacity execeeded "+location.identification);
    }

    if(warehouse.stock>warehouse.capacity){
      throw new IllegalArgumentException("Stock cannot be greater than capacity");
    }


    // if all went well, create the warehouse
    warehouse.createdAt= LocalDateTime.now();
    warehouseStore.create(warehouse);
  }
}
