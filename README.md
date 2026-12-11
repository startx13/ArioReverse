# ArioReverse

**A lightweight, dependency-free reverse proxy written entirely in Java.**

*An ArioSoft project — The Peak of Useless Tech.*

---

## About

ArioReverse is a lightweight HTTP reverse proxy designed for homelabs, private networks, self-hosted services and experimental infrastructure.

The project was born from a simple idea: why install an existing reverse proxy when you can write your own?

ArioReverse relies exclusively on the Java Standard Library, without external frameworks or dependencies.

## Features

- Hostname-based routing
- HTTP and HTTPS upstream connections
- TLS 1.3 support
- Virtual thread concurrency
- Bidirectional data streaming
- Thread-safe routing table
- XML-based configuration
- Graphical configuration file selector
- Custom multi-level logging engine
- Millisecond-precision timestamps
- Configurable listening port
- Zero external dependencies

## Architecture

ArioReverse reads the initial HTTP request, extracts the Host header, identifies the appropriate backend and establishes a bidirectional connection.

```text
                    Client
                       |
                       v
                 ArioReverse
                       |
                  RouteTable
                 /          \
                v            v
          HTTP Backend   HTTPS Backend
```

The backend is selected once per TCP connection.

## Requirements

- Java Development Kit 27 for the current project build configuration
- Apache Ant or Apache NetBeans
- A compatible operating system
- Network connectivity to the configured backends

The underlying virtual thread API requires Java 21 or later.

## Installation

Clone the repository:

```bash
git clone https://github.com/startx13/ArioReverse.git
cd ArioReverse
```

Build the project:

```bash
ant clean jar
```

Run ArioReverse:

```bash
java -jar dist/ArioReverse.jar
```

Alternatively, open the project directly in Apache NetBeans.

## Configuration

ArioReverse uses an XML configuration file named `ario_reverse.xml`.

The application automatically searches for this file in its working directory. If the file cannot be found, a graphical file selection dialog is displayed when a graphical environment is available.

### Example configuration

```xml
<?xml version="1.0" encoding="UTF-8"?>

<ArioReverse>

    <Settings>
        <ListenAddress>0.0.0.0</ListenAddress>
        <ListenPort>8080</ListenPort>
        <LogLevel>INFO</LogLevel>
    </Settings>

    <Routes>

        <Route host="homeassistant.example.com">
            <IP>192.168.1.10</IP>
            <Port>8123</Port>
            <SSL>false</SSL>
        </Route>

        <Route host="proxmox.example.com">
            <IP>192.168.1.20</IP>
            <Port>8006</Port>
            <SSL>true</SSL>
        </Route>

    </Routes>

</ArioReverse>
```

Each route associates an incoming hostname with a backend IP address, port and TLS setting.

The `SSL` parameter determines whether TLS is used between ArioReverse and the backend.

`ListenAddress` is currently parsed and logged but is not yet applied to the listening socket.

## Logging

ArioReverse includes its own lightweight logging engine, based on a decision matrix for efficient log-level filtering.

Supported logging levels:

| Level | Description |
|---|---|
| TRACE | Detailed transport information |
| DEBUG | Connection and TLS diagnostics |
| INFO | General operational information |
| WARNING | Non-critical issues |
| ERROR | Connection and proxy errors |
| FATAL | Critical application failures |
| OFF | Disable logging |

Example output:

```text
[2026-12-11 02:24:55.033] [INFO] Loading configuration
[2026-12-11 02:24:55.038] [INFO] Loaded routes: 2
[2026-12-11 02:24:55.041] [INFO] ArioReverse started
[2026-12-11 02:24:55.041] [INFO] Listening on port 8080
```

## Testing

A route can be tested without configuring a DNS server:

```bash
curl -v -H "Host: homeassistant.example.com" \
http://localhost:8080/
```

For permanent deployment, configure your local DNS server to resolve the desired hostnames to the ArioReverse server.

## Project structure

```text
ArioReverse/
├── src/
│   └── arioreverse/
│       ├── ArioReverse.java
│       ├── Settings.java
│       ├── Route.java
│       ├── RouteTable.java
│       └── ProxyLog.java
├── nbproject/
├── build.xml
└── manifest.mf
```

| Component | Responsibility |
|---|---|
| ArioReverse | Core proxy and transport engine |
| Settings | XML configuration management |
| Route | Backend definition |
| RouteTable | Hostname-based routing |
| ProxyLog | Logging engine |

## Security and limitations

ArioReverse is currently experimental software intended for development and trusted private networks.

- Upstream TLS certificate verification is currently disabled.
- Incoming client connections use unencrypted HTTP.
- Routing is performed per connection rather than per HTTP request.
- Full HTTP protocol validation and resource management are still under development.

Do not expose the current implementation directly to the public Internet.

## Roadmap

- [x] HTTP reverse proxy
- [x] HTTPS upstream support
- [x] Virtual thread concurrency
- [x] XML configuration
- [x] Custom logging engine
- [ ] HTTPS listener
- [ ] Configurable certificate verification
- [ ] Listener address binding
- [ ] HTTP request-level routing
- [ ] Load balancing
- [ ] Backend health checks
- [ ] Automatic failover
- [ ] Traffic statistics
- [ ] Dynamic configuration reload
- [ ] Solaris compatibility testing

## License

To be determined.

## About ArioSoft

ArioSoft is an independent experimental software development project dedicated to reinventing the wheel for educational purposes, technical curiosity and questionable entertainment.

Founded in 2026.

**ArioSoft — The Peak of Useless Tech.**

*Written in Java. Tested on Linux. Dreaming of Solaris.*

*Why install it when you can write it?*
