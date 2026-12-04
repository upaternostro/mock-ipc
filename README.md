# mock-ipc

A small library to help unit testing TCP servers and clients.

## Introduction

This library abstracts `java.net.Socket` to make it possible to unit test servers and/or clients.

## Requirements

- Java 8 or later
- Maven

## License

This software is licensed under EUPL v1.2 or above. See LICENSE.md for full license text.

## Usage

Write your server (client) using an `Endpoint` instead of a `Socket`. When creating the server (client), choose the right implementation using `EndpointFactory`.

At the moment, just two kinds of `Endpoint`s are available:

1. Socket based `Endpoint`;
2. Pipe based `Endpoint`.

The first one should be used for production, while the second one for unit testing.

In this way, the code you write and use in production and in unit tests is exactly the same.

To allocate an `Endpoint`, use `EndpointFactory`:

```java
Endpoint serverEndpoint = EndpointFactory.getFactory().getSocketEndpoint(socket);
```

for a socket based server endpoint, while

```java
Endpoint clientEndpoint = EndpointFactory.getFactory().getSocketEndpoint(inetAddr, port);
```

allocates a socket based client endpoint and

```java
Channel c2s = new Channel();
Channel s2c = new Channel();
Endpoint serverEndpoint = EndpointFactory.getFactory().getPipeEndpoint(s2c, c2s);
Endpoint clientEndpoint = EndpointFactory.getFactory().getPipeEndpoint(c2s, s2c);
```

shoud be used to obtain the pipe based ones.

### Two flavors of socket endpoint

`EndpointFactory` offers three overloads of `getSocketEndpoint`, for the two sides of a connection:

- `getSocketEndpoint(Socket socket)` — wraps an **already-connected** socket, typically the one returned by `ServerSocket.accept()`. Use this on the **server** side; the resulting endpoint is immediately usable, no need to call `connect()`.
- `getSocketEndpoint(InetAddress inetAddr, int port)` — configures an endpoint with a target address and port, but does **not** connect yet. Use this on the **client** side, then call `endpoint.connect()` before using its streams:
- `getSocketEndpoint(InetAddress inetAddr, int port, int connectTimeout)` — the same as the previous one, with a connect timeout in milliseconds: `connect()` gives up after that time (zero means no timeout).

```java
Endpoint clientEndpoint = EndpointFactory.getFactory().getSocketEndpoint(inetAddr, port);
clientEndpoint.connect();
```

In the server code, use

```java
InputStream inputStream = serverEndpoint.getInputStream();
OutputStream outputStream = serverEndpoint.getOutputStream();
```

### Timeouts and keep alive

A socket based `Endpoint` can be given a connect timeout, a read timeout and TCP keep alive, all through the `Endpoint` interface:

- `setConnectTimeout(int millis)` — how long `connect()` waits for the connection (it can also be given to `getSocketEndpoint(inetAddr, port, connectTimeout)`);
- `setReadTimeout(int millis)` — how long a read on the input stream waits for data before throwing a `SocketTimeoutException`;
- `setKeepAlive(boolean on)` — enables TCP keep alive probes.

Zero (`Endpoint.INFINITE_TIMEOUT`, the default) means no timeout, and negative values are refused with an `IllegalArgumentException`. The options can be set before `connect()`, and are applied when the socket is created, or on a connected endpoint, where they take effect immediately. After a `SocketTimeoutException` the endpoint can still be used, but the protocol spoken over it may be in the middle of a message: usually the right thing to do is to close the connection.

Pipe based endpoints have no timeouts: the options are accepted and ignored, so the same code runs unchanged in production and in unit tests. Keep alive probes are sent by the operating system after a long idle time (typically two hours on Linux), so they are no substitute for a read timeout.

### Overriding the implementations

`EndpointFactory` resolves the concrete `Endpoint` classes (and its own implementation class) by name, and looks them up in an optional `EndpointFactory.properties` file placed next to `EndpointFactory` on the classpath. If the file, or a given property, is missing, the built-in defaults are used. The available keys are:

| Property | Overrides |
| --- | --- |
| `org.paternostro.mock.ipc.EndpointFactory.class` | the `EndpointFactory` implementation itself |
| `org.paternostro.mock.ipc.PipeEndpoint.class` | the pipe based `Endpoint` implementation |
| `org.paternostro.mock.ipc.ServerSocketEndpoint.class` | the socket based server side `Endpoint` implementation |
| `org.paternostro.mock.ipc.ClientSocketEndpoint.class` | the socket based client side `Endpoint` implementation |

## Example

See `TestServer` and/or `TestClient` for sample client/server code, and `TestMockIPC` for how they are wired together and exercised with pipe based endpoints in a JUnit test.

## Compile

Compile the library using Maven with:

```
mvn install
```

## Documentation

The public API is documented with Javadoc. Generate it locally with:

```
mvn javadoc:javadoc
```

The generated HTML is written to an `apidocs` folder under `target` (with the current version of
the Maven Javadoc plugin, `target/reports/apidocs`; the exact location depends on the plugin version).

Note that the entire public and protected API includes `@since` tags, which indicate the version in
which each class or member was first introduced; however, for members that do not have a specific
`@since` tag, one should refer to the version indicated for their respective container (for example,
the class, enum, etc.).

## Credits

* [Lasse Koskela](https://coderanch.com/u/25523/Lasse-Koskela) on Coderanch: [JUnit and Sockets](https://coderanch.com/t/95928/engineering/JUnit-Sockets#496738)
* Anthropic Claude for Javadocs
