package arioreverse;

import java.net.ServerSocket;
import java.net.Socket;


import arioreverse.ProxyLog.LogLevel;

public class ArioReverse {

    

    public static void main(String[] args) throws Exception {

        Settings.startup();

        ServerSocket server = new ServerSocket(Settings.getPort());

        ProxyLog.logMsg(
                "ArioReverse started",
                LogLevel.INFO
        );

        ProxyLog.logMsg(
                "Listening on port " + Settings.getPort(),
                LogLevel.INFO
        );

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