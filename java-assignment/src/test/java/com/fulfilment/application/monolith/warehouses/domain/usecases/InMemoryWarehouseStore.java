package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.ArrayList;
import java.util.List;

/** Simple fake of the WarehouseStore port for plain unit tests (no DB, no Quarkus). */
class InMemoryWarehouseStore implements WarehouseStore {

  final List<Warehouse> all = new ArrayList<>();

  static Warehouse warehouse(String bu, String location, int capacity, int stock) {
    var w = new Warehouse();
    w.businessUnitCode = bu;
    w.location = location;
    w.capacity = capacity;
    w.stock = stock;
    return w;
  }

  InMemoryWarehouseStore with(Warehouse w) {
    all.add(w);
    return this;
  }

  List<Warehouse> archived() {
    return all.stream().filter(w -> w.archivedAt != null).toList();
  }

  @Override
  public List<Warehouse> getAll() {
    return all.stream().filter(w -> w.archivedAt == null).toList();
  }

  @Override
  public void create(Warehouse warehouse) {
    all.add(warehouse);
  }

  @Override
  public void update(Warehouse warehouse) {
    if (all.contains(warehouse)) {
      return; // same instance already stored (use cases modify the object they loaded)
    }
    Warehouse current = findByBusinessUnitCode(warehouse.businessUnitCode);
    current.location = warehouse.location;
    current.capacity = warehouse.capacity;
    current.stock = warehouse.stock;
    current.archivedAt = warehouse.archivedAt;
  }

  @Override
  public void remove(Warehouse warehouse) {
    all.removeIf(w -> w.businessUnitCode.equals(warehouse.businessUnitCode));
  }

  @Override
  public Warehouse findByBusinessUnitCode(String buCode) {
    return all.stream()
        .filter(w -> w.archivedAt == null && w.businessUnitCode.equals(buCode))
        .findFirst()
        .orElse(null);
  }
}
