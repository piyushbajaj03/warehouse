package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static com.fulfilment.application.monolith.warehouses.domain.usecases.InMemoryWarehouseStore.warehouse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fulfilment.application.monolith.location.LocationGateway;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class CreateWarehouseUseCaseTest {

  private InMemoryWarehouseStore store;
  private CreateWarehouseUseCase useCase;

  @BeforeEach
  void setUp() {
    store = new InMemoryWarehouseStore();
    useCase = new CreateWarehouseUseCase(store, new LocationGateway());
  }

  private IllegalArgumentException rejected(Warehouse w) {
    return assertThrows(IllegalArgumentException.class, () -> useCase.create(w));
  }

  @Test
  void createsValidWarehouse() {
    useCase.create(warehouse("MWH.100", "AMSTERDAM-001", 50, 10));

    Warehouse created = store.findByBusinessUnitCode("MWH.100");
    assertNotNull(created);
    assertNotNull(created.createdAt);
  }

  @Test
  void rejectsMissingMandatoryFields() {
    rejected(warehouse(null, "AMSTERDAM-001", 10, 1));
    rejected(warehouse("MWH.100", null, 10, 1));
    var noCapacity = warehouse("MWH.100", "AMSTERDAM-001", 10, 1);
    noCapacity.capacity = null;
    rejected(noCapacity);
    var noStock = warehouse("MWH.100", "AMSTERDAM-001", 10, 1);
    noStock.stock = null;
    rejected(noStock);
  }

  @Test
  void rejectsNonPositiveCapacityOrNegativeStock() {
    rejected(warehouse("MWH.100", "AMSTERDAM-001", 0, 0));
    rejected(warehouse("MWH.100", "AMSTERDAM-001", 10, -1));
  }

  @Test
  void rejectsDuplicateBusinessUnitCode() {
    store.with(warehouse("MWH.100", "AMSTERDAM-001", 10, 1));

    var e = rejected(warehouse("MWH.100", "AMSTERDAM-001", 10, 1));
    assertTrue(e.getMessage().contains("already exists"));
  }

  @Test
  void rejectsInvalidLocation() {
    rejected(warehouse("MWH.100", "UNKNOWN-001", 10, 1));
  }

  @Test
  void rejectsWhenMaxNumberOfWarehousesReached() {
    store.with(warehouse("MWH.001", "ZWOLLE-001", 10, 1)); // ZWOLLE-001 allows 1

    var e = rejected(warehouse("MWH.100", "ZWOLLE-001", 10, 1));
    assertTrue(e.getMessage().contains("Maximum number of warehouses"));
  }

  @Test
  void rejectsWhenLocationCapacityExceeded() {
    store.with(warehouse("MWH.001", "AMSTERDAM-001", 90, 1)); // AMSTERDAM-001 max 100

    var e = rejected(warehouse("MWH.100", "AMSTERDAM-001", 20, 1));
    assertTrue(e.getMessage().contains("Capacity"));
  }

  @Test
  void rejectsStockGreaterThanCapacity() {
    var e = rejected(warehouse("MWH.100", "AMSTERDAM-001", 10, 11));
    assertTrue(e.getMessage().contains("Stock"));
    assertEquals(0, store.getAll().size());
  }
}
