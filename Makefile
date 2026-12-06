IMAGE := bond-pricer

.PHONY: build run test

build:
    docker build -t $(IMAGE) .

run: build
	docker run --rm $(IMAGE)

test:
	./mvnw -q test