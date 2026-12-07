package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.fulfilment.application.monolith.warehouses.adapters.database.DbWarehouse;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.warehouse.api.WarehouseResource;
import com.warehouse.api.beans.Warehouse;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import jakarta.validation.constraints.NotNull;
import org.jboss.resteasy.reactive.ResponseStatus;

import java.util.List;
import java.util.NoSuchElementException;

@RequestScoped
public class WarehouseResourceImpl implements WarehouseResource {

  @Inject private WarehouseRepository warehouseRepository;
  @Inject CreateWarehouseOperation createWarehouseOperation;
  @Inject ReplaceWarehouseOperation replaceWarehouseOperation;
  @Inject ArchiveWarehouseOperation archiveWarehouseOperation;

  @Override
  public List<Warehouse> listAllWarehousesUnits() {
    return warehouseRepository.list("archivedAt is null").stream().map(this::toWarehouseResponse).toList();
  }

  @Override
  @Transactional
  @ResponseStatus(201)
  public Warehouse createANewWarehouseUnit(@NotNull Warehouse data) {
    // TODO Auto-generated method stub
    var warehouse = toDomain(data, data.getBusinessUnitCode());
    execute(() -> createWarehouseOperation.create(warehouse));
    return toWarehouseResponse(findActiveByBusinessUnitCode(warehouse.businessUnitCode));
    // throw new UnsupportedOperationException("Unimplemented method 'createANewWarehouseUnit'");
  }

  @Override
  public Warehouse getAWarehouseUnitByID(String id) {
    // TODO Auto-generated method stub
    return toWarehouseResponse(findActiveById(id));
  }

  @Override
  @Transactional
  public void archiveAWarehouseUnitByID(String id) {
    // TODO Auto-generated method stub
    DbWarehouse entity = findActiveById(id);
    warehouseRepository.getEntityManager()
            .createNativeQuery("delete from store_fulfilment where warehouseBusinessUnitCode = :bu")
            .setParameter("bu", entity.businessUnitCode)
            .executeUpdate();

    execute(() -> archiveWarehouseOperation.archive(entity.toWarehouse()));
    //throw new UnsupportedOperationException("Unimplemented method 'archiveAWarehouseUnitByID'");
  }

  @Override
  @Transactional
  public Warehouse replaceTheCurrentActiveWarehouse(
      String businessUnitCode, @NotNull Warehouse data) {
    // TODO Auto-generated method stub
    var warehouse = toDomain(data, businessUnitCode);
    execute(() -> replaceWarehouseOperation.replace(warehouse));
    return toWarehouseResponse(findActiveByBusinessUnitCode(businessUnitCode));
    //  throw new UnsupportedOperationException(
  //      "Unimplemented method 'replaceTheCurrentActiveWarehouse'");
  }

  private Warehouse toWarehouseResponse(DbWarehouse entity) {
    var response = new Warehouse();
    response.setId(String.valueOf(entity.id));
    response.setBusinessUnitCode(entity.businessUnitCode);
    response.setLocation(entity.location);
    response.setCapacity(entity.capacity);
    response.setStock(entity.stock);
    return response;
  }

  private void execute(Runnable action) {
    try {
      action.run();
    } catch (NoSuchElementException e) {
      throw new WebApplicationException(e.getMessage(), 404);
    } catch (IllegalArgumentException e) {
      throw new WebApplicationException(e.getMessage(), 400);
    }
  }

  private DbWarehouse findActiveByBusinessUnitCode(String businessUnitCode) {
    DbWarehouse entity = warehouseRepository
            .find("businessUnitCode = ?1 and archivedAt is null", businessUnitCode)
            .firstResult();
    if (entity == null) {
      throw new WebApplicationException("Warehouse " + businessUnitCode + " not found", 404);
    }
    return entity;
  }


  private com.fulfilment.application.monolith.warehouses.domain.models.Warehouse toDomain(
          Warehouse data, String businessUnitCode) {
    var warehouse = new com.fulfilment.application.monolith.warehouses.domain.models.Warehouse();
    warehouse.businessUnitCode = businessUnitCode;
    warehouse.location = data.getLocation();
    warehouse.capacity = data.getCapacity();
    warehouse.stock = data.getStock();
    return warehouse;
  }

  private DbWarehouse findActiveById(String id) {
    try {
      DbWarehouse entity = warehouseRepository.findById(Long.valueOf(id));
      if (entity != null && entity.archivedAt == null) {
        return entity;
      }
    } catch (NumberFormatException ignored) {
      // not found
    }
    throw new WebApplicationException("Warehouse with id " + id + " not found", 404);
  }
}
