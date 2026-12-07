# Java Code Assignment

This is a short code assignment that explores various aspects of software development, including API implementation, documentation, persistence layer handling, and testing.

## About the assignment

You will find the tasks of this assignment on [CODE_ASSIGNMENT](CODE_ASSIGNMENT.md) file

## About the code base

This is based on https://github.com/quarkusio/quarkus-quickstarts

### Requirements

To compile and run this demo you will need:

- JDK 17+

In addition, you will need either a PostgreSQL database, or Docker to run one.

### Configuring JDK 17+

Make sure that `JAVA_HOME` environment variables has been set, and that a JDK 17+ `java` command is on the path.

## Building the demo

Execute the Maven build on the root of the project:

```sh
./mvnw package
```

## Running the demo

### Live coding with Quarkus

The Maven Quarkus plugin provides a development mode that supports
live coding. To try this out:

```sh
./mvnw quarkus:dev
```

In this mode you can make changes to the code and have the changes immediately applied, by just refreshing your browser.

    Hot reload works even when modifying your JPA entities.
    Try it! Even the database schema will be updated on the fly.

## (Optional) Run Quarkus in JVM mode

When you're done iterating in developer mode, you can run the application as a conventional jar file.

First compile it:

```sh
./mvnw package
```

Next we need to make sure you have a PostgreSQL instance running (Quarkus automatically starts one for dev and test mode). To set up a PostgreSQL database with Docker:

```sh
docker run -it --rm=true --name quarkus_test -e POSTGRES_USER=quarkus_test -e POSTGRES_PASSWORD=quarkus_test -e POSTGRES_DB=quarkus_test -p 15432:5432 postgres:13.3
```

Connection properties for the Agroal datasource are defined in the standard Quarkus configuration file,
`src/main/resources/application.properties`.

Then run it:

```sh
java -jar ./target/quarkus-app/quarkus-run.jar
```
    Have a look at how fast it boots.
    Or measure total native memory consumption...


## See the demo in your browser

Navigate to:

<http://localhost:8080/index.html>


Have fun, and join the team of contributors!

## Troubleshooting

Using **IntelliJ**, in case the generated code is not recognized and you have compilation failures, you may need to add `target/.../jaxrs` folder as "generated sources".


=============================================================================My work=============

Prerequisites

- JDK 17+
- Docker
- PostgreSQL 13+, either installed locally or run in Docker (step 1)

All commands run from the java-assignment/ folder.

1. Start PostgreSQL

The app expects Postgres on localhost:5432 with user quarkus, password quarkus_test, and these databases:
- quarkus_test for the application
- warehouse_test for the tests

Using Docker:
docker run -d --name warehouse-db -e POSTGRES_USER=quarkus -e POSTGRES_PASSWORD=quarkus_test -e POSTGRES_DB=quarkus_test -p 5432:5432 postgres:16
docker exec warehouse-db psql -U quarkus -c "CREATE DATABASE warehouse_test;"

Using an existing local Postgres:
CREATE ROLE quarkus WITH LOGIN PASSWORD 'quarkus_test';
CREATE DATABASE quarkus_test OWNER quarkus;
CREATE DATABASE warehouse_test OWNER quarkus;

Tables and seed data are created automatically when the app starts.

2. Run the tests and check coverage

./mvnw clean test          # Windows: .\mvnw.cmd clean test
The coverage report is written to target/site/jacoco/index.html.

3. Run the application

Option A: dev mode
./mvnw quarkus:dev -Dquarkus.http.port=8081

Option B: as a jar
./mvnw clean package -DskipTests
java -Dquarkus.http.port=8081 -jar target/quarkus-app/quarkus-run.jar

Option C: as a Docker container
./mvnw clean package -DskipTests
docker build -f src/main/docker/Dockerfile.jvm -t warehouse-app:latest .
docker run -d --name warehouse-app -p 8081:8080 \
--add-host=host.docker.internal:host-gateway \
-e _PROD_QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://host.docker.internal:5432/quarkus_test \
-e _PROD_QUARKUS_DATASOURCE_USERNAME=quarkus \
-e _PROD_QUARKUS_DATASOURCE_PASSWORD=quarkus_test \
warehouse-app:latest

Option D: Jenkins. Create a Pipeline job using java-assignment/JenkinsFile. It builds the jar and the Docker image, then deploys the container on port 8081.


 cases: 1
================================================

Additionals fulfilments key has been added to have constraints. 

2  same Product in different warehouse. 

curl -i -X PUT http://localhost:8081/store/1 -H "Content-Type: application/json" -d '{
"name": "TONSTAD", "quantityProductsInStock": 10,
"fulfilments": [
{"productId": 1, "warehouseBusinessUnitCode": "MWH.001"},
{"productId": 1, "warehouseBusinessUnitCode": "MWH.012"}
]}'
HTTP/1.1 200 OK
content-length: 178
Content-Type: application/json;charset=UTF-8

{"id":1,"name":"TONSTAD","quantityProductsInStock":10,"fulfilments":[{"productId":1,"warehouseBusinessUnitCode":"MWH.001"},{"productId":1,"warehouseBusinessUnitCode":"MWH.012"}]}

==========================================================================
Constrainst 1

curl -i -X PUT http://localhost:8081/store/1 -H "Content-Type: application/json" -d '{
"name": "TONSTAD", "quantityProductsInStock": 10,
"fulfilments": [
{"productId": 1, "warehouseBusinessUnitCode": "MWH.001"},
{"productId": 1, "warehouseBusinessUnitCode": "MWH.012"},
{"productId": 1, "warehouseBusinessUnitCode": "MWH.023"}
]}'
HTTP/1.1 409 Conflict
Content-Type: application/json;charset=UTF-8
content-length: 135

{"exceptionType":"jakarta.ws.rs.WebApplicationException","code":409,"error":"Product 1 can be fulfilled by max 2 warehouses per store"}





