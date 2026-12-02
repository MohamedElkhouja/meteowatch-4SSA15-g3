# API Gateway

The Spring Cloud Gateway discovers services registered in Eureka and creates
routes dynamically. Notification also has an explicit route; it coexists with
the dynamic routes and uses a separate path.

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

## Static Notification Route

Notification has an explicit route that preserves its API path:

```text
http://localhost:8080/api/notifications/hello
    -> lb://NOTIFICATION/api/notifications/hello
```

The route path is configured statically, while `lb://NOTIFICATION` still uses
Eureka to select a healthy notification instance. The dynamic
`/notification/**` route remains enabled and unchanged.

## Static Alertes-Vigilance Route

The gateway listens on port `8080`; Alertes-Vigilance is expected on port
`8081`. The gateway removes the `/alertes` prefix before forwarding:

```text
http://localhost:8080/alertes/api/alerts
    -> http://localhost:8081/api/alerts
```
