# inventory-warning-system (backend skeleton)

This folder is a **multi-module Maven** skeleton for:
- inv-gateway (Spring Cloud Gateway + Nacos)
- inv-inventory-service (MyBatis-Plus + MySQL + RocketMQ producer)
- inv-warning-service (MyBatis-Plus + MySQL + RocketMQ consumer)
- inv-common (shared DTO/Result/JWT utils)

## How to run (local)

1) Start middleware (your existing compose under `deploy/`):
```powershell
cd D:\Develop\Project\Ali\inventory-warning-system\deploy
docker compose up -d
```

2) Build all modules:
```powershell
cd D:\Develop\Project\Ali\inventory-warning-system
mvn -DskipTests clean package
```

3) Run in 3 terminals:
```powershell
mvn -pl inv-inventory-service spring-boot:run
mvn -pl inv-warning-service spring-boot:run
mvn -pl inv-gateway spring-boot:run
```

## Default ports
- inv-inventory-service: 8081
- inv-warning-service:   8082
- inv-gateway:           8088
- Nacos:                 8848
- RocketMQ namesrv:      9876
- MySQL (host):          3307

> For host ports & container names, follow your `deploy/docker-compose.yml`.
