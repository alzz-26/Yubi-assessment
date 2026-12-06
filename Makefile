IMAGE := bond-pricer

.PHONY: build run test bench

build:
	docker build -t $(IMAGE) .

run: build
	docker run --rm $(IMAGE)

test:
	./mvnw -q test

bench: build
	docker run --rm --entrypoint java $(IMAGE) -cp app.jar com.yubi.bond.bench.Benchmark 100000