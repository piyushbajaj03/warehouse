package com.fulfilment.application.monolith.warehouses.adapters.database;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@ApplicationScoped
public class WarehouseRepository implements WarehouseStore, PanacheRepository<DbWarehouse> {

  @Override
  public List<Warehouse> getAll() {
    return list("archivedAt is null").stream().map(DbWarehouse::toWarehouse).toList();
  }

  @Override
  public void create(Warehouse warehouse) {
    DbWarehouse entity = new DbWarehouse();
    entity.businessUnitCode=warehouse.businessUnitCode;
    entity.createdAt = warehouse.createdAt!=null?warehouse.createdAt:LocalDateTime.now();
    copyFields(warehouse,entity);
    persist(entity);

    //throw new UnsupportedOperationException("Unimplemented method 'create'");
  }

  private void copyFields(Warehouse warehouse, DbWarehouse entity) {
   entity.location= warehouse.location;
   entity.capacity=warehouse.capacity;
   entity.stock=warehouse.stock;
   entity.archivedAt=warehouse.archivedAt;
  }

  @Override
  public void update(Warehouse warehouse) {
    // TODO Auto-generated method upstub
    DbWarehouse entity = find("businessUnitCode = ?1 and archivedAt is null",warehouse.businessUnitCode).firstResult();
    if(entity==null){
      throw new NoSuchElementException("warehouse"+warehouse.businessUnitCode);
    }
    copyFields(warehouse,entity);
    persist(entity);
  }

  @Override
  public void remove(Warehouse warehouse) {
    // TODO Auto-generated method stub
    delete("businessUnitCode = ?1",warehouse.businessUnitCode);
  }

  @Override
  public Warehouse findByBusinessUnitCode(String buCode) {
    // TODO Auto-generated method stub
    DbWarehouse entity = find("businessUnitCode=?1 and archivedAt is null",buCode).firstResult();
    if(entity==null){
      return null;
    }
     return entity.toWarehouse();//throw new UnsupportedOperationException("Unimplemented method 'findById'");
  }
}
