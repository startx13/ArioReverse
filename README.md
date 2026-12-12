# ArioReverse

**A lightweight, dependency-free HTTP/HTTPS reverse proxy written entirely in Java.**

![Java](https://img.shields.io/badge/Java-27-orange)
![Dependencies](https://img.shields.io/badge/dependencies-zero-brightgreen)
![HTTPS](https://img.shields.io/badge/HTTPS-supported-brightgreen)
![License](https://img.shields.io/badge/license-GPL--3.0-blue)
![Status](https://img.shields.io/badge/status-experimental-yellow)

*An ArioSoft project — The Peak of Useless Tech.*

## About

ArioReverse is a lightweight reverse proxy designed for homelabs, private networks, self-hosted services and experimental infrastructure.

Built exclusively with the Java Standard Library, it combines hostname-based routing, TLS termination and virtual-thread concurrency without external frameworks or runtime libraries.

The project was born from a simple idea: **why install an existing reverse proxy when you can write your own?**

## Features

- Concurrent HTTP and optional HTTPS listeners.
- Client-side TLS termination using a Java-compatible keystore (including PKCS#12).
- Independent HTTP or HTTPS upstream connections, with TLS 1.3 support subject to JVM and peer negotiation.
- Hostname-based routing using the HTTP `Host` header.
- Virtual threads for client handling and bidirectional streaming.
- Thread-safe routing table backed by `ConcurrentHashMap`.
- XML-based configuration with basic XXE protection.
- Graphical configuration file selector when a desktop environment is available.
- Custom multi-level logging with millisecond-precision timestamps.
- Initial read and TLS handshake timeouts, a 32 KiB initial header limit, and HTTP 404 responses for unknown hosts.
- Zero external runtime dependencies.

## Architecture

```text
                  Clients
                     |
          +----------+----------+
          |                     |
     HTTP listener        HTTPS listener
          |              (TLS termination)
          +----------+----------+
                     |
               ClientHandler
               Read HTTP Host
                     |
                 RouteTable
                     |
          +----------+----------+
          |                     |
     HTTP backend         HTTPS backend
```

Each incoming connection is assigned a virtual thread. HTTPS clients complete a TLS handshake before the initial HTTP headers are parsed. The backend is selected once per TCP connection, after which the original headers and subsequent traffic are streamed bidirectionally.

Client-side and upstream TLS are independent: all four combinations are supported.

| Client → ArioReverse | ArioReverse → Backend |
| --- | --- |
| HTTP | HTTP |
| HTTP | HTTPS |
| HTTPS | HTTP |
| HTTPS | HTTPS |

## Requirements

- JDK 27, as specified by the current NetBeans build configuration.
- Apache Ant or Apache NetBeans to build the project.
- Network access to the configured backends.
- A keystore containing a private key and its certificate when HTTPS is enabled.

The virtual thread API itself is available starting with Java 21. Using an older JDK than the configured target requires adjusting the build configuration.

## Build and run

```bash
git clone https://github.com/startx13/ArioReverse.git
cd ArioReverse
ant clean jar
```

Create `ario_reverse.xml` in your working directory using the example below, then start the application:

```bash
java -jar dist/ArioReverse.jar
```

Alternatively, open the project directly in Apache NetBeans.

If the configuration file is missing, ArioReverse opens a file chooser in graphical environments. In headless environments, the missing configuration causes startup to fail.

## Configuration

### Example: HTTP and HTTPS

Save the following as `ario_reverse.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<ArioReverse>
    <Settings>
        <ListenAddress>0.0.0.0</ListenAddress>
        <ListenPort>8080</ListenPort>
        <LogLevel>INFO</LogLevel>

        <Https>
            <Port>8443</Port>
            <KeyStorePath>arioreverse.p12</KeyStorePath>
            <KeyStorePassword>changeit</KeyStorePassword>
        </Https>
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

The addresses and password above are examples. Replace them with your own values.

### General settings

| XML element | Description |
| --- | --- |
| `ListenAddress` | Bind address for HTTPS. The HTTP listener currently binds to the wildcard address regardless of this setting. |
| `ListenPort` | HTTP listening port. HTTP remains enabled when HTTPS is configured. |
| `LogLevel` | Optional logging verbosity. |
| `Https` | Optional HTTPS configuration block. Omit it for HTTP-only operation. |

### HTTPS settings

| XML element | Description |
| --- | --- |
| `Port` | HTTPS listening port, from 1 to 65535; must differ from `ListenPort`. |
| `KeyStorePath` | Absolute keystore path, or a path relative to the XML configuration file. |
| `KeyStorePassword` | Password used to load the keystore and initialize the key manager. |

The `<Https>` block can also be placed directly under `<ArioReverse>`. The block inside `<Settings>` takes precedence if both are present.

A keystore must contain at least one private-key entry with its certificate. The listener uses a JVM TLS context and its default protocol and cipher configuration.

### Routes

| XML element / attribute | Description |
| --- | --- |
| `host` | Incoming HTTP hostname. Use lowercase hostnames without a port. |
| `IP` | Backend address. |
| `Port` | Backend listening port. |
| `SSL` | `true` enables TLS to the backend; `false` uses plain TCP for HTTP. |

**Important:** `<Https>` controls encryption between the client and ArioReverse. `<SSL>` controls encryption between ArioReverse and the backend. They are entirely independent.

## TLS certificates

### Generate a self-signed certificate for local testing

Use the JDK's `keytool` to create a PKCS#12 keystore:

```bash
keytool -genkeypair \
  -alias arioreverse \
  -keyalg RSA -keysize 2048 \
  -validity 365 \
  -storetype PKCS12 \
  -keystore arioreverse.p12 \
  -dname "CN=homeassistant.example.com" \
  -ext "SAN=dns:homeassistant.example.com,dns:proxmox.example.com"
```

Enter a keystore password when prompted and use the same password in the XML configuration. Keep the keystore next to the configuration file or set its absolute path.

### Import an existing certificate and private key

If you already have a PEM certificate chain and its private key, OpenSSL can package them into a PKCS#12 keystore:

```bash
openssl pkcs12 -export \
  -in fullchain.pem \
  -inkey privkey.pem \
  -out arioreverse.p12 \
  -name arioreverse
```

Use a certificate covering the hostnames served by the HTTPS listener. Per-route certificates and explicit SNI-based certificate configuration are not implemented. Certificates are loaded at startup; restart the application after replacing the keystore.

Never commit private keys, keystores or configuration files containing real passwords. Restrict access to these files on the host.

## Testing

No DNS changes are required for local testing.

### HTTP with curl

```bash
curl -v -H 'Host: homeassistant.example.com' \
  http://127.0.0.1:8080/
```

### HTTPS with curl

```bash
curl -vk --resolve homeassistant.example.com:8443:127.0.0.1 \
  https://homeassistant.example.com:8443/
```

`-k` disables client-side certificate verification for self-signed certificate testing only. With a trusted certificate, omit it.

### Chromium

```bash
chromium --user-data-dir=/tmp/arioreverse-test \
  --host-resolver-rules="MAP homeassistant.example.com 127.0.0.1" \
  https://homeassistant.example.com:8443/
```

A self-signed certificate will produce a browser warning. For isolated local testing only, you can add `--ignore-certificate-errors` to this command. Do not use that flag in your everyday browser profile.

For permanent deployment, configure your DNS server to resolve the desired hostnames to the ArioReverse server. Standard HTTP and HTTPS ports (80 and 443) may require additional operating-system privileges or configuration.

## Logging

ArioReverse includes a custom lightweight logging engine with log-level filtering and millisecond-precision timestamps.

| Level | Description |
| --- | --- |
| `TRACE` | Detailed transport and streaming information |
| `DEBUG` | Connection lifecycle and TLS handshake diagnostics |
| `INFO` | General operational and routing information |
| `WARNING` | Non-critical issues and connection timeouts |
| `ERROR` | Proxy, connection and TLS errors |
| `FATAL` | Critical application or configuration failures |
| `OFF` | Disable logging |

Example messages (timestamps and addresses omitted for clarity):

```text
[INFO] ArioReverse started
[INFO] Listening for HTTP on 0.0.0.0/0.0.0.0:8080
[INFO] Listening for HTTPS on /0.0.0.0:8443
[DEBUG] Client TLS handshake completed: TLSv1.3
[INFO] homeassistant.example.com -> 192.168.1.10:8123
[TRACE] Starting bidirectional tunnel
```

## Project structure

```text
ArioReverse/
├── src/
│   └── arioreverse/
│       ├── ArioReverse.java
│       ├── ClientHandler.java
│       ├── Settings.java
│       ├── Route.java
│       ├── RouteTable.java
│       └── ProxyLog.java
├── nbproject/
├── build.xml
├── manifest.mf
├── LICENSE
└── README.md
```

| Component | Responsibility |
| --- | --- |
| `ArioReverse` | Application entry point, listener lifecycle and connection dispatch |
| `ClientHandler` | TLS handshakes, initial HTTP header parsing, backend selection and bidirectional transport |
| `Settings` | XML configuration, keystore loading and HTTPS socket factory initialization |
| `Route` | Backend address, port and TLS configuration |
| `RouteTable` | Concurrent hostname-to-backend mapping |
| `ProxyLog` | Multi-level logging engine |

## Security and current limitations

ArioReverse is experimental software intended for development and trusted private networks. HTTPS support is not, on its own, a guarantee of production-grade security.

- Upstream TLS certificate and hostname verification are disabled. Upstream encryption therefore does not authenticate the backend.
- Routing is connection-based rather than request-based. Subsequent requests on a persistent connection are forwarded to the initially selected backend.
- HTTP traffic is still accepted; automatic HTTP-to-HTTPS redirects are not implemented.
- HTTP listener address binding is not yet implemented; `ListenAddress` applies to HTTPS only.
- HTTP/2, HTTP/3, explicit per-host TLS certificate selection and mutual TLS are not implemented.
- Original HTTP headers are forwarded unchanged; automatic `X-Forwarded-*` header generation is not implemented.
- Resource limits, idle tunnel timeouts, full HTTP validation and production hardening remain areas for development.

Do not expose the current implementation directly to the public Internet.

## Roadmap

- [x] HTTP reverse proxy
- [x] HTTPS upstream support
- [x] Virtual thread concurrency
- [x] XML configuration and custom logging engine
- [x] Dedicated client handler
- [x] HTTPS listener and TLS termination
- [x] Keystore-based certificate configuration
- [x] Concurrent HTTP and HTTPS listeners
- [ ] Configurable upstream certificate verification
- [ ] HTTP listener address binding
- [ ] HTTP-to-HTTPS redirection
- [ ] Forwarded header support
- [ ] HTTP request-level routing
- [ ] Per-host certificates / explicit SNI configuration
- [ ] Load balancing
- [ ] Backend health checks and automatic failover
- [ ] Traffic statistics
- [ ] Dynamic configuration and certificate reload
- [ ] Solaris compatibility testing

## License

ArioReverse is licensed under the GNU General Public License, version 3. See [LICENSE](LICENSE) for details.

## About ArioSoft

ArioSoft is an independent experimental software development project dedicated to reinventing the wheel for educational purposes, technical curiosity and questionable entertainment.

Founded in 2026.

**ArioSoft — The Peak of Useless Tech.**

*Written in Java. Tested on Linux. Dreaming of Solaris.*

*Why install it when you can write it?*
