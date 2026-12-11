/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package arioreverse;

/**
 *
 * @author leo
 */
public class Route 
{
    private String ip;
    private int port;
    private boolean ssl;
    
    public Route(String ip, int port, boolean ssl)
    {
        this.ip = ip;
        this.port = port;
        this.ssl = ssl;
    }
    
    public String getIP()
    {
        return this.ip;
    }
    
    public int getPort()
    {
        return this.port;
    }
    
    public boolean isSSL()
    {
        return this.ssl;
    }
}
