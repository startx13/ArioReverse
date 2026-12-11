package arioreverse;

import java.io.File;
import java.io.IOException;
import java.awt.GraphicsEnvironment;
import java.util.Locale;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import arioreverse.ProxyLog.LogLevel;

public final class Settings {

    private static String address;
    private static int port;

    private Settings() {}

    public static void startup() throws Exception {

        try {
            File file = new File("ario_reverse.xml");

            if (!file.exists()) {

                ProxyLog.logMsg(
                        "Configuration file not found",
                        LogLevel.WARNING
                );

                file = selectFile();
            }

            DocumentBuilderFactory factory =
                    DocumentBuilderFactory.newInstance();

            // Protezione XXE
            factory.setFeature(
                    "http://apache.org/xml/features/disallow-doctype-decl",
                    true
            );

            factory.setExpandEntityReferences(false);
            factory.setXIncludeAware(false);

            Document doc = factory.newDocumentBuilder().parse(file);
            doc.getDocumentElement().normalize();

            Element settings = (Element) doc
                    .getElementsByTagName("Settings").item(0);

            // Caricamento impostazioni generali
            address = getValue(settings, "ListenAddress");
            port = Integer.parseInt(
                    getValue(settings, "ListenPort")
            );

            // Caricamento livello di logging
            NodeList logLevelNodes =
                    settings.getElementsByTagName("LogLevel");

            if (logLevelNodes.getLength() > 0) {

                ProxyLog.setLogLevel(
                        LogLevel.valueOf(
                                logLevelNodes.item(0)
                                        .getTextContent()
                                        .trim()
                                        .toUpperCase(Locale.ROOT)
                        )
                );
            }

            ProxyLog.logMsg(
                    "Loading configuration: "
                    + file.getAbsolutePath(),
                    LogLevel.INFO
            );

            ProxyLog.logMsg(
                    "Log level: " + ProxyLog.getLogLevel(),
                    LogLevel.DEBUG
            );

            // Caricamento routing table
            NodeList routes = doc.getElementsByTagName("Route");

            for (int i = 0; i < routes.getLength(); i++) {

                Element route = (Element) routes.item(i);

                String host = route.getAttribute("host");
                String ip = getValue(route, "IP");

                int routePort = Integer.parseInt(
                        getValue(route, "Port")
                );

                boolean ssl = Boolean.parseBoolean(
                        getValue(route, "SSL")
                );

                RouteTable.routeAdd(host, ip, routePort, ssl);

                ProxyLog.logMsg(
                        "Loaded route: " + host
                        + " -> " + ip + ":" + routePort
                        + " [SSL: " + ssl + "]",
                        LogLevel.INFO
                );
            }

            ProxyLog.logMsg(
                    "Configuration loaded successfully",
                    LogLevel.INFO
            );

            ProxyLog.logMsg(
                    "Listen address: " + address,
                    LogLevel.INFO
            );

            ProxyLog.logMsg(
                    "Listen port: " + port,
                    LogLevel.INFO
            );

            ProxyLog.logMsg(
                    "Loaded routes: " + routes.getLength(),
                    LogLevel.INFO
            );

        } catch (Exception ex) {

            ProxyLog.logMsg(
                    "Configuration loading failed: " + ex,
                    LogLevel.FATAL
            );

            throw ex;
        }
    }

    private static File selectFile() throws IOException {

        if (GraphicsEnvironment.isHeadless()) {
            throw new IOException(
                    "ario_reverse.xml not found"
            );
        }

        ProxyLog.logMsg(
                "Opening configuration file selector",
                LogLevel.DEBUG
        );

        JFileChooser chooser = new JFileChooser();

        chooser.setDialogTitle(
                "ArioReverse - Select configuration file"
        );

        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);

        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        "XML Configuration", "xml"
                )
        );

        if (chooser.showOpenDialog(null)
                == JFileChooser.APPROVE_OPTION) {

            return chooser.getSelectedFile();
        }

        throw new IOException("No configuration file selected");
    }

    private static String getValue(Element element, String tag)
            throws IOException {

        if (element == null)
            throw new IOException("Missing configuration section");

        NodeList nodes = element.getElementsByTagName(tag);

        if (nodes.getLength() == 0)
            throw new IOException("Missing XML tag: " + tag);

        return nodes.item(0).getTextContent().trim();
    }

    public static String getAddress() {
        return address;
    }

    public static int getPort() {
        return port;
    }
}