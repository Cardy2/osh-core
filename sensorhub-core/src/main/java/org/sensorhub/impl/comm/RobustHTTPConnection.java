/***************************** BEGIN LICENSE BLOCK ***************************

The contents of this file are subject to the Mozilla Public License, v. 2.0.
If a copy of the MPL was not distributed with this file, You can obtain one
at http://mozilla.org/MPL/2.0/.

Software distributed under the License is distributed on an "AS IS" basis,
WITHOUT WARRANTY OF ANY KIND, either express or implied. See the License
for the specific language governing rights and limitations under the License.
 
Copyright (C) 2012-2016 Sensia Software LLC. All Rights Reserved.
 
******************************* END LICENSE BLOCK ***************************/

package org.sensorhub.impl.comm;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;


import org.sensorhub.api.sensor.SensorConfig;
import org.sensorhub.impl.module.AbstractModule;


/**
 * <p>
 * Helper class for handling automatic reconnections to HTTP services
 * </p>
 *
 * @author Alex Robin
 * @since Jun 29, 2016
 */
public abstract class RobustHTTPConnection extends RobustIPConnection
{
    
    
    public RobustHTTPConnection(AbstractModule<?> module, RobustIPConnectionConfig config, String remoteServiceName)
    {
        super(module, config, remoteServiceName);
    }

    protected void prepareHttpConnection(HttpURLConnection conn) throws IOException
    {
        // default: do nothing
        // Can @Override to implement necessary code (e.g., set authentication headers)
    }

    protected void prepareHttpConnection(HttpURLConnection conn, String requestKey, String scheme, String requestValue) throws IOException
    {
        // default: do nothing
        // Can @Override to implement necessary code (e.g., set authentication headers)
    }
    
    private HttpURLConnection tryConnectHTTP(String url, String postData) throws IOException
    {
        URL urlObj = new URL(url);

        // try to connect to URL
        HttpURLConnection conn = null;
        try
        {
            conn = (HttpURLConnection)urlObj.openConnection();
            
            // Set timeouts FIRST (before any connection establishment in Java 21)
            conn.setConnectTimeout(connectConfig.connectTimeout);
            conn.setReadTimeout(connectConfig.connectTimeout);
            
            // Set request method before prepareHttpConnection (Java 21 requires this order)
            // Default to GET, will be changed to POST later if needed
            conn.setRequestMethod(postData != null ? "POST" : "GET");
            
            // Prepare connection (e.g., set authentication headers)
            // This must be called after setRequestMethod but before connect()
            prepareHttpConnection(conn);
            
            if (postData != null)
            {
//                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
            }

        }
        catch (IOException e)
        {
            // test DNS and TCP connection to get more precise error message
            int port = urlObj.getPort();
            boolean tcpOk = tryConnectTCP(urlObj.getHost(), (port < 0) ? 80 : port);
            
            // send HTTP error message only if TCP was ok
            // otherwise TCP error message has already been sent
            if (tcpOk)
                module.reportError("Cannot connect to HTTP server", e, true);
            
            return null;
        }
        
        if (postData != null)
        {
            // send POST data
            try (BufferedWriter out = new BufferedWriter(new OutputStreamWriter(conn.getOutputStream())))
            {
                out.write(postData);
            }
        }


        // check response error code
        int errorCode = conn.getResponseCode();

        if (errorCode < 0)
            throw new IOException("Received invalid HTTP response");
        else if (errorCode >= 400)
        {
            // NEW: Inspect WWW-Authenticate header for 401 (Unauthorized)
            if (errorCode == 401)
            {
                String authHeader = conn.getHeaderField("WWW-Authenticate");
                if (authHeader != null && !authHeader.isEmpty()) {
                    module.reportError("401 Unauthorized. Server auth challenge: " + authHeader, null, false); // No exception, just log

                    int spaceIndex = authHeader.indexOf(' ');
                    String scheme = authHeader.substring(0, spaceIndex);
                    String params = authHeader.substring(spaceIndex + 1);

                    int eqIndex = params.indexOf('=');
                    String key = params.substring(0, eqIndex);

                    String value = params.substring(eqIndex + 1).replace("\"", "");

                    try {
                        conn = (HttpURLConnection) urlObj.openConnection();

                        // Set timeouts FIRST (before any connection establishment in Java 21)
                        conn.setConnectTimeout(connectConfig.connectTimeout);
                        conn.setReadTimeout(connectConfig.connectTimeout);

                        // Set request method before prepareHttpConnection (Java 21 requires this order)
                        // Default to GET, will be changed to POST later if needed
                        conn.setRequestMethod(postData != null ? "POST" : "GET");

                        // Prepare connection (e.g., set authentication headers)
                        // This must be called after setRequestMethod but before connect()
                        prepareHttpConnection(conn, key, scheme, value);

                        if (postData != null) {
//                conn.setRequestMethod("POST");
                            conn.setDoOutput(true);
                        }

                    } catch (IOException e) {
                        // test DNS and TCP connection to get more precise error message
                        int port = urlObj.getPort();
                        boolean tcpOk = tryConnectTCP(urlObj.getHost(), (port < 0) ? 80 : port);

                        // send HTTP error message only if TCP was ok
                        // otherwise TCP error message has already been sent
                        if (tcpOk)
                            module.reportError("Cannot connect to HTTP server", e, true);

                        return null;
                    }

                    if (postData != null) {
                        // send POST data
                        try (BufferedWriter out = new BufferedWriter(new OutputStreamWriter(conn.getOutputStream()))) {
                            out.write(postData);
                        }
                    }
                }
                    int errorCode2 = conn.getResponseCode();

                    // OPTIONAL: Parse for MD5 algorithm to confirm Java 21 mismatch
//                    if (containsAlgorithm(authHeader, "MD5"))
//                    {
//                        module.reportError("Digest auth uses insecure MD5 algorithm (disabled in Java 21 by default). " +
//                                "Set -Dhttp.auth.digest.reEnabledAlgorithms=MD5 to enable.", null, true);
//                    }
//                }
//                else
//                {
//                    module.reportError("401 Unauthorized but no WWW-Authenticate header provided by server.", null, false);
//                }
            }

            // Re-throw for other errors or after logging
            throw new IOException("Received HTTP error code " + conn.getResponseCode());
        }
//        if (errorCode < 0)
//            throw new IOException("Received invalid HTTP response");
//        else if (errorCode >= 400)
//            throw new IOException("Received HTTP error code " + conn.getResponseCode());
//
        return conn;
    }

    private boolean containsAlgorithm(String authHeader, String algorithm)
    {
        if (authHeader == null) return false;
        String lowerHeader = authHeader.toLowerCase();
        String lowerAlgo = algorithm.toLowerCase();
        // Look for "algorithm=<value>" – handles quoted or unquoted values
        int algoIndex = lowerHeader.indexOf("algorithm=");
        if (algoIndex != -1)
        {
            String algoPart = lowerHeader.substring(algoIndex + 10); // Skip "algorithm="
            // Trim until comma or end, handling quotes
            int endIndex = algoPart.indexOf(',');
            if (endIndex != -1) algoPart = algoPart.substring(0, endIndex);
            algoPart = algoPart.trim().replace("\"", ""); // Remove quotes
            return algoPart.equals(lowerAlgo);
        }
        return false;
    }

    /**
     * Try to connect to URL using GET method
     * @param url URL to connect to
     * @return Connection object or null if connection was unsuccessful but can be retried
     * @throws IOException if connection was unsuccessful and shouldn't be retried
     */
    public HttpURLConnection tryConnectGET(String url) throws IOException
    {
        return tryConnectHTTP(url, null);        
    }
    
    
    /**
     * Try to connect to URL and send POST data
     * @param url URL to connect to
     * @param postData data to send as POST
     * @return Connection object or null if connection was unsuccessful but can be retried
     * @throws IOException if connection was unsuccessful and shouldn't be retried
     */
    public HttpURLConnection tryConnectPOST(String url, String postData) throws IOException
    {
        return tryConnectHTTP(url, postData);
    }
}
