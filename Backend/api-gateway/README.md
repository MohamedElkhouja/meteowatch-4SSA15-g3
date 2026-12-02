# API Gateway

The Spring Cloud Gateway discovers services registered in Eureka and creates
routes dynamically. No per-service route configuration is required.

## Run

Start Eureka first, then run this service from this directory:

```powershell
..\..\..\mvnw.cmd spring-boot:run
```

The gateway listens on `http://localhost:8080` and registers with Eureka as
`API-GATEWAY`. The Eureka server URL defaults to `http://localhost:8761/eureka/`.

## Dynamic routes

For each registered service, the gateway creates a route using its lowercase
Eureka service ID as the first path segment. It removes that segment before
forwarding the request. For example, if `NOTIFICATION` is registered:

```text
http://localhost:8080/notification/api/notifications/hello
    -> http://<notification-instance>/api/notifications/hello
```

The destination instance is selected through Eureka load balancing. The
service must be registered and running for its route to return a response.
