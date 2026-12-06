# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
Stop exposing JPA entities directly as API payloads. Use DTOs.

Follows layer designed and move transcation boundaries and cross-cutting concerns out of Rest resource into the service/use-case laer and centralize error

```txt

```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
Pros: Easy to review API changes in a PR, cosmumers can work in parallel and Consistent naming,validation
Cons: Tends to leak internals into the API.
My choice: I would write OpenAPI specs for Product and Store and generate interface same way as warehourse for consisteny
```
----
3. Given the need to balance through testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
``` 
Add failure test for duplicate business unit code, invalid location, max number of warhourses, max capacity per location
```