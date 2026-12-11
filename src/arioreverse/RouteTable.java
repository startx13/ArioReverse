/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package arioreverse;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 *
 * @author leo
 */
public class RouteTable 
{
    private static Map<String,Route> routes = new ConcurrentHashMap<>();
    
    public static void routeAdd(String host, String ip, int port, boolean ssl)
    {
        routes.put(host, new Route(ip, port, ssl));
    }
    
    public static Route getRoute(String host)
    {
        return routes.get(host);
    }
}
