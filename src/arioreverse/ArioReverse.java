package arioreverse;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

import arioreverse.ProxyLog.LogLevel;

public class ArioReverse {

    public static void main(String[] args) throws Exception {

        Settings.startup();

        Settings.HttpsSettings httpsSettings = Settings.getHttpsSettings();
        try (ServerSocket http = new ServerSocket(Settings.getPort());
                ServerSocket https = httpsSettings == null ? null
                        : httpsSettings.socketFactory().createServerSocket(
                                httpsSettings.port(), 0,
                                InetAddress.getByName(Settings.getAddress()))) {
            ProxyLog.logMsg("ArioReverse started", LogLevel.INFO);
            ProxyLog.logMsg("Listening for HTTP on " + http.getLocalSocketAddress(),
                    LogLevel.INFO);

            if (https == null) {
                ProxyLog.logMsg("HTTPS listener disabled. Add an <Https> block to enable it.",
                        LogLevel.INFO);
            } else {
                ProxyLog.logMsg("Listening for HTTPS on " + https.getLocalSocketAddress(),
                        LogLevel.INFO);
                Thread.startVirtualThread(() -> {
                    try (https) {
                        acceptClients(https);
                    } catch (IOException ex) {
                        ProxyLog.logMsg("HTTPS listener stopped: " + ex, LogLevel.ERROR);
                    }
                });
            }

            acceptClients(http);
        }
    }

    private static void acceptClients(ServerSocket server) throws IOException {
        while (true) {
            Socket client = server.accept();

            ProxyLog.logMsg(
                    "Accepted connection from "
                    + client.getInetAddress().getHostAddress(),
                    LogLevel.DEBUG
            );

            Thread.startVirtualThread(() -> {
                ClientHandler.handleClient(client);
            });
        }
    }
}
