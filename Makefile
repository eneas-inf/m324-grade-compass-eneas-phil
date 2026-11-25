-include .env

SONAR_HOST_URL ?= http://sonarqube:9000
SONAR_NETWORK ?= sonar-net

export MSYS_NO_PATHCONV=1

ifeq ($(OS),Windows_NT)
DOCKER_USER :=
else
DOCKER_USER := --user "$$(id -u):$$(id -g)"
endif

.PHONY:test

test:
	cd backend && mvn test

.PHONY:clean

clean:
	cd backend && mvn clean

.PHONY:coverage

coverage:
	cd backend && mvn test dependency:copy-dependencies

.PHONY:linting

linting: coverage
ifndef SONAR_TOKEN
	$(error SONAR_TOKEN fehlt: .env.example nach .env kopieren und Token eintragen)
endif
	docker run --rm $(DOCKER_USER) --network $(SONAR_NETWORK) \
		-e SONAR_HOST_URL=$(SONAR_HOST_URL) \
		-e SONAR_TOKEN=$(SONAR_TOKEN) \
		-v "$(CURDIR):/usr/src" \
		sonarsource/sonar-scanner-cli

.PHONY:docker

docker:
	docker build -t grade-compass-backend:latest backend

.PHONY:docker-clean

docker-clean:
	-docker rm -f grade-compass-backend gc-backend-1 gc-backend-2
	cd backend && docker compose down
	-docker rmi grade-compass-backend:latest grade-compass-backend:1.0 grade-compass-backend:2.0
