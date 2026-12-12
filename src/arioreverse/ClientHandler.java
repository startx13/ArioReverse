/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package arioreverse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Locale;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/**
 *
 * @author leo
 */
public class ClientHandler 
{
    private static final SSLSocketFactory SSL_FACTORY =
            createSSLFactory();
    
        public static void handleClient(Socket client) {

        try (client) {
            client.setSoTimeout(10000);

            if (client instanceof SSLSocket tlsClient) {
                tlsClient.startHandshake();
                ProxyLog.logMsg(
                        "Client TLS handshake completed: "
                        + tlsClient.getSession().getProtocol(),
                        ProxyLog.LogLevel.DEBUG
                );
            }

            InputStream in = client.getInputStream();
            ByteArrayOutputStream headers =
                    new ByteArrayOutputStream();

            int b;
            int last = 0;

            // Lettura degli header HTTP
            while ((b = in.read()) != -1) {
                headers.write(b);
                last = (last << 8) | b;

                if (last == 0x0D0A0D0A)
                    break;

                if (headers.size() >= 32768)
                    throw new IOException("Headers too large");
            }

            if (last != 0x0D0A0D0A)
                return;

            ProxyLog.logMsg(
                    "Received " + headers.size()
                    + " bytes of HTTP headers",
                    ProxyLog.LogLevel.TRACE
            );

            String request = headers.toString(
                    StandardCharsets.ISO_8859_1
            );

            String host = null;

            // Estrazione hostname
            for (String line : request.split("\r\n")) {
                if (line.regionMatches(
                        true, 0, "Host:", 0, 5)) {

                    host = line.substring(5).trim();
                    break;
                }
            }

            if (host == null || host.isEmpty()) {

                ProxyLog.logMsg(
                        "Missing HTTP Host header",
                        ProxyLog.LogLevel.WARNING
                );

                return;
            }

            host = host.toLowerCase(Locale.ROOT);
            host = host.split(":", 2)[0];

            // Routing
            ProxyLog.logMsg(
                    "Received request for: [" + host
                    + "] From IP: "
                    + client.getInetAddress().getHostAddress(),
                    ProxyLog.LogLevel.INFO
            );

            Route serv = RouteTable.getRoute(host);

            if (serv == null) {

                ProxyLog.logMsg(
                        "No route found for: " + host,
                        ProxyLog.LogLevel.WARNING
                );

                client.getOutputStream().write(
                        ("HTTP/1.1 404 Not Found\r\n"
                        + "Content-Length: 0\r\n"
                        + "Connection: close\r\n\r\n")
                        .getBytes(StandardCharsets.US_ASCII)
                );

                return;
            }

            ProxyLog.logMsg(
                    host + " -> "
                    + serv.getIP() + ":" + serv.getPort(),
                    ProxyLog.LogLevel.INFO
            );

            // Connessione al backend
            try (Socket upstream = serv.isSSL()
                    ? SSL_FACTORY.createSocket(
                            serv.getIP(), serv.getPort())
                    : new Socket(
                            serv.getIP(), serv.getPort())) {

                ProxyLog.logMsg(
                        "Upstream connection established: "
                        + serv.getIP() + ":" + serv.getPort(),
                        ProxyLog.LogLevel.DEBUG
                );

                // Gestione TLS verso il backend
                if (upstream instanceof SSLSocket sslSocket) {

                    sslSocket.setSoTimeout(10000);
                    sslSocket.startHandshake();
                    sslSocket.setSoTimeout(0);

                    ProxyLog.logMsg(
                            "TLS handshake completed: "
                            + sslSocket.getSession().getProtocol()
                            + " - "
                            + sslSocket.getSession().getCipherSuite(),
                            ProxyLog.LogLevel.DEBUG
                    );
                }

                // Disabilita il timeout per il tunnel
                client.setSoTimeout(0);

                // Inoltra gli header originali
                headers.writeTo(upstream.getOutputStream());

                ProxyLog.logMsg(
                        "Starting bidirectional tunnel",
                        ProxyLog.LogLevel.TRACE
                );

                // Client -> Backend
                Thread.startVirtualThread(() -> {
                    try {

                        long transferred = in.transferTo(
                                upstream.getOutputStream()
                        );

                        upstream.shutdownOutput();

                        ProxyLog.logMsg(
                                "Client -> Backend: "
                                + transferred + " bytes transferred",
                                ProxyLog.LogLevel.TRACE
                        );

                    } catch (IOException ex) {

                        ProxyLog.logMsg(
                                "Client -> Backend stream closed: "
                                + ex.getMessage(),
                                ProxyLog.LogLevel.DEBUG
                        );

                        try {
                            upstream.close();
                        } catch (IOException ignored) {}
                    }
                });

                // Backend -> Client
                long transferred = upstream.getInputStream()
                        .transferTo(client.getOutputStream());

                ProxyLog.logMsg(
                        "Backend -> Client: "
                        + transferred + " bytes transferred",
                        ProxyLog.LogLevel.TRACE
                );

                ProxyLog.logMsg(
                        "Upstream connection closed",
                        ProxyLog.LogLevel.DEBUG
                );
            }

        } catch (SocketTimeoutException ex) {

            ProxyLog.logMsg(
                    "Connection timed out: "
                    + client.getInetAddress().getHostAddress(),
                    ProxyLog.LogLevel.WARNING
            );

        } catch (SSLHandshakeException ex) {

            ProxyLog.logMsg(
                    "TLS handshake failed: " + ex,
                    ProxyLog.LogLevel.ERROR
            );

        } catch (IOException ex) {

            ProxyLog.logMsg(
                    "Proxy error: " + ex,
                    ProxyLog.LogLevel.ERROR
            );

        } finally {

            ProxyLog.logMsg(
                    "Client connection closed: "
                    + client.getInetAddress().getHostAddress(),
                    ProxyLog.LogLevel.DEBUG
            );
        }
    }

    private static SSLSocketFactory createSSLFactory() {

        try {

            TrustManager[] trustAll = new TrustManager[]{
                new X509TrustManager() {

                    @Override
                    public X509Certificate[] getAcceptedIssuers() {
                        return new X509Certificate[0];
                    }

                    @Override
                    public void checkClientTrusted(
                            X509Certificate[] certs,
                            String authType) {
                    }

                    @Override
                    public void checkServerTrusted(
                            X509Certificate[] certs,
                            String authType) {
                    }
                }
            };

            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, trustAll, new SecureRandom());

            return context.getSocketFactory();

        } catch (GeneralSecurityException ex) {

            ProxyLog.logMsg(
                    "Unable to initialize TLS context: " + ex,
                    ProxyLog.LogLevel.FATAL
            );

            throw new IllegalStateException(
                    "Unable to initialize TLS context", ex
            );
        }
    }
}
