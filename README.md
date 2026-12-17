# echo-native

An echo service built on the JDK's built-in `HttpServer`, built with Gradle and compiled to a GraalVM native image.

## Build & Run

Requires GraalVM JDK 25.

```bash
./gradlew nativeCompile
./build/native/nativeCompile/echo          # listens on 8080 by default; override with PORT=9000
```

Open http://localhost:8080 and type anything into the input box to see it echoed back.

To run on the JVM: `./gradlew run`

## API

`POST /echo`

```bash
curl -X POST localhost:8080/echo -d '{"message":"hello"}'
# {"message":"hello","length":5,"time":"2026-12-17T02:22:45.176Z"}
```

Returns `400 {"error": "..."}` for an invalid request body and `405` for non-POST requests.
