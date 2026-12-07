package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static com.fulfilment.application.monolith.warehouses.domain.usecases.InMemoryWarehouseStore.warehouse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fulfilment.application.monolith.location.LocationGateway;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ReplaceWarehouseUseCaseTest {

  private InMemoryWarehouseStore store;
  private ReplaceWarehouseUseCase useCase;

  @BeforeEach
  void setUp() {
    store = new InMemoryWarehouseStore().with(warehouse("MWH.001", "ZWOLLE-001", 30, 10));
    useCase = new ReplaceWarehouseUseCase(store, new LocationGateway());
  }

  private IllegalArgumentException rejected(Warehouse w) {
    return assertThrows(IllegalArgumentException.class, () -> useCase.replace(w));
  }

  @Test
  void replacesWarehouseAndArchivesOldOne() {
    useCase.replace(warehouse("MWH.001", "ZWOLLE-001", 40, 10));

    Warehouse active = store.findByBusinessUnitCode("MWH.001");
    assertEquals(40, active.capacity);
    assertNull(active.archivedAt);
    assertNotNull(active.createdAt);
    assertEquals(1, store.archived().size());
  }

  @Test
  void replacesIntoAnotherLocation() {
    useCase.replace(warehouse("MWH.001", "AMSTERDAM-001", 50, 10));

    assertEquals("AMSTERDAM-001", store.findByBusinessUnitCode("MWH.001").location);
  }

  @Test
  void rejectsMissingMandatoryFields() {
    rejected(warehouse(null, "ZWOLLE-001", 30, 10));
    rejected(warehouse("MWH.001", null, 30, 10));
    var noCapacity = warehouse("MWH.001", "ZWOLLE-001", 30, 10);
    noCapacity.capacity = null;
    rejected(noCapacity);
    var noStock = warehouse("MWH.001", "ZWOLLE-001", 30, 10);
    noStock.stock = null;
    rejected(noStock);
  }

  @Test
  void unknownWarehouseThrowsNotFound() {
    assertThrows(NoSuchElementException.class,
        () -> useCase.replace(warehouse("MWH.999", "ZWOLLE-001", 30, 10)));
  }

  @Test
  void rejectsInvalidLocation() {
    rejected(warehouse("MWH.001", "UNKNOWN-001", 30, 10));
  }

  @Test
  void rejectsWhenTargetLocationIsFull() {
    store.with(warehouse("MWH.023", "TILBURG-001", 30, 5)); // TILBURG-001 allows 1

    var e = rejected(warehouse("MWH.001", "TILBURG-001", 30, 10));
    assertTrue(e.getMessage().contains("Maximum number of warehouses"));
  }

  @Test
  void rejectsWhenLocationCapacityExceeded() {
    var e = rejected(warehouse("MWH.001", "ZWOLLE-001", 41, 10)); // ZWOLLE-001 max 40
    assertTrue(e.getMessage().contains("Capacity"));
  }

  @Test
  void rejectsCapacityThatCannotAccommodateOldStock() {
    var e = rejected(warehouse("MWH.001", "ZWOLLE-001", 5, 10));
    assertTrue(e.getMessage().contains("accommodate"));
  }

  @Test
  void rejectsStockMismatch() {
    var e = rejected(warehouse("MWH.001", "ZWOLLE-001", 30, 11));
    assertTrue(e.getMessage().contains("Stock must match"));
    assertEquals(0, store.archived().size()); // nothing archived on failure
  }
}
