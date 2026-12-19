.PHONY: install build test run frontend docker-build docker-up docker-down

install:
	./mvnw -B -q dependency:go-offline
	cd frontend && npm ci

build:
	cd frontend && npm run build
	rm -rf src/main/resources/static
	mkdir -p src/main/resources/static
	cp -r frontend/dist/frontend/browser/. src/main/resources/static/
	./mvnw -B -DskipTests package

test:
	./mvnw -B test
	cd frontend && npm run build

run:
	./mvnw spring-boot:run

frontend:
	cd frontend && npm start

docker-build:
	docker build -t expense-calculator-spring-angular .

docker-up:
	docker compose up --build

docker-down:
	docker compose down
