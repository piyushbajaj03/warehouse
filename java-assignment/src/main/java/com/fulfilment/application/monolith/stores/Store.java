package com.fulfilment.application.monolith.stores;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;

import java.util.List;

@Entity
@Cacheable
public class Store extends PanacheEntity {

  @Column(length = 40, unique = true)
  public String name;

  public int quantityProductsInStock;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "store_fulfilment", joinColumns = @JoinColumn(name = "store_id"))
  public List<StoreFulfilment> fulfilments;

  public Store() {}

  public Store(String name) {
    this.name = name;
  }
}
