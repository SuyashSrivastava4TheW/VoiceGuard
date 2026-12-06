.PHONY: test run docker-run

test:
	mvn -B clean verify

run: test
	bash tests/run_e2e.sh

docker-run:
	docker build -t voiceguard .
	docker run --rm -p 8080:8080 voiceguard
