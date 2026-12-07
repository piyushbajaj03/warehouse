package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static com.fulfilment.application.monolith.warehouses.domain.usecases.InMemoryWarehouseStore.warehouse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

public class ArchiveWarehouseUseCaseTest {

  @Test
  void archivesActiveWarehouse() {
    var store = new InMemoryWarehouseStore().with(warehouse("MWH.001", "ZWOLLE-001", 30, 10));

    new ArchiveWarehouseUseCase(store).archive(warehouse("MWH.001", null, 0, 0));

    assertNull(store.findByBusinessUnitCode("MWH.001"));
    assertEquals(1, store.archived().size());
  }

  @Test
  void unknownWarehouseThrowsNotFound() {
    var useCase = new ArchiveWarehouseUseCase(new InMemoryWarehouseStore());

    assertThrows(NoSuchElementException.class,
        () -> useCase.archive(warehouse("MWH.999", null, 0, 0)));
  }
}
