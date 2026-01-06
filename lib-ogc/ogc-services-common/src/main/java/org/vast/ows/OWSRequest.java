/***************************** BEGIN LICENSE BLOCK ***************************

 The contents of this file are subject to the Mozilla Public License Version
 1.1 (the "License"); you may not use this file except in compliance with
 the License. You may obtain a copy of the License at
 http://www.mozilla.org/MPL/MPL-1.1.html
 
 Software distributed under the License is distributed on an "AS IS" basis,
 WITHOUT WARRANTY OF ANY KIND, either express or implied. See the License
 for the specific language governing rights and limitations under the License.
 
 The Original Code is the "OGC Service Framework".
 
 The Initial Developer of the Original Code is the VAST team at the
 University of Alabama in Huntsville (UAH). <http://vast.uah.edu>
 Portions created by the Initial Developer are Copyright (C) 2007
 the Initial Developer. All Rights Reserved.

 Please Contact Mike Botts <mike.botts@uah.edu> for more information.
 
 Contributor(s): 
    Alexandre Robin <robin@nsstc.uah.edu>
 
******************************* END LICENSE BLOCK ***************************/

package org.vast.ows;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.xml.namespace.QName;
import org.vast.ogc.OGCRegistry;


/**
 * <p>
 * Base class for all OWS style request objects
 * </p>
 *
 * @author Alex Robin
 * @since Oct 27, 2005
 * */
public class OWSRequest
{
	protected final static String EXCEPTION_MIME_TYPE = "application/vnd.ogc.se_xml";
	
	protected transient HttpServletRequest httpRequest;
	protected transient HttpServletResponse httpResponse;
	protected transient OutputStream outputStream;
	protected String getServer;
	protected String postServer;
	protected String service;
	protected String version;
	protected String operation;
    protected String exceptionType;
    protected Map<QName, Object> extensions;
    protected String soapVersion;
    protected int connectTimeOut = 5000;
    protected Map<String, String> httpHeaders;
    protected String authorizationHeader;
    
    
    public OWSRequest()
    {
    	exceptionType = EXCEPTION_MIME_TYPE;
    	extensions = new HashMap<QName, Object>();
    	httpHeaders = new HashMap<String, String>();
    }
    
    
    /**
	 * Method used to normalize server KVP endpoint (always add ? or &) 
	 * @param url
	 * @return normalized endpoint string
	 */
	public static String checkServer(String url)
    {
    	if (url == null) return null;
		
		// Sometimes the server name already contains the ?
        // It can also contain a first argument and the final &
        String firstChar = "?";
        if (url.endsWith("&") || url.endsWith("?"))
            firstChar = "";
        else if (url.indexOf("?") != -1)
            firstChar = "&";
        
        return url + firstChar;
    }
	
	
	public OutputStream getResponseStream()
	{
		if (outputStream != null)
		{
		    return outputStream;
		}
		else
		{
		    try
    	    {
    			return httpResponse.getOutputStream();
    		}
		    catch (IOException e)
		    {
    			throw new IllegalStateException("Cannot obtain HTTP response stream", e);
    		}
		}
	}
	
	
	public void setResponseStream(OutputStream os)
	{
	    this.outputStream = os;
	}

	
	public String getGetServer()
	{
		return getServer;
	}


	public void setGetServer(String getServer)
	{
		this.getServer = checkServer(getServer);
	}


	public String getPostServer()
	{
		return postServer;
	}


	public void setPostServer(String postServer)
	{
		this.postServer = checkServer(postServer);
	}


	public String getOperation()
	{
		return operation;
	}


	public void setOperation(String operation)
	{
		this.operation = operation;
	}


	public String getService()
	{
		return service;
	}


	public void setService(String service)
	{
		this.service = service;
	}


	public String getVersion()
	{
		return version;
	}
	
	
	public String getNormalizedVersion()
	{
		return OGCRegistry.normalizeVersionString(version);
	}


	public void setVersion(String version)
	{
		this.version = version;
	}


    public String getExceptionType()
    {
        return exceptionType;
    }


    public void setExceptionType(String exceptionType)
    {
        this.exceptionType = exceptionType;
    }
    
    
    public Map<QName, Object> getExtensions()
	{
		return extensions;
	}
    

    public HttpServletRequest getHttpRequest()
	{
		return httpRequest;
	}


	public void setHttpRequest(HttpServletRequest httpRequest)
	{
		this.httpRequest = httpRequest;
	}
	
	
	public HttpServletResponse getHttpResponse()
	{
		return httpResponse;
	}


	public void setHttpResponse(HttpServletResponse httpResponse)
	{
		this.httpResponse = httpResponse;
	}


    public String getSoapVersion()
    {
        return soapVersion;
    }


    public void setSoapVersion(String soapVersion)
    {
        this.soapVersion = soapVersion;
    }


    public int getConnectTimeOut()
    {
        return connectTimeOut;
    }


    public void setConnectTimeOut(int connectTimeOut)
    {
        this.connectTimeOut = connectTimeOut;
    }
    
    
    /**
     * Gets the map of custom HTTP headers to include in the request
     * @return map of header name to header value
     */
    public Map<String, String> getHttpHeaders()
    {
        return httpHeaders;
    }
    
    
    /**
     * Sets a custom HTTP header
     * @param name header name
     * @param value header value
     */
    public void setHttpHeader(String name, String value)
    {
        if (httpHeaders == null)
            httpHeaders = new HashMap<String, String>();
        httpHeaders.put(name, value);
    }
    
    
    /**
     * Gets a custom HTTP header value
     * @param name header name
     * @return header value or null if not set
     */
    public String getHttpHeader(String name)
    {
        if (httpHeaders == null)
            return null;
        return httpHeaders.get(name);
    }
    
    
    /**
     * Sets the Authorization header value directly
     * @param authorizationHeader full Authorization header value (e.g., "Bearer token123" or "Basic base64string")
     */
    public void setAuthorizationHeader(String authorizationHeader)
    {
        this.authorizationHeader = authorizationHeader;
    }
    
    
    /**
     * Gets the Authorization header value
     * @return Authorization header value or null if not set
     */
    public String getAuthorizationHeader()
    {
        return authorizationHeader;
    }
    
    
    /**
     * Sets OAuth Bearer token (convenience method)
     * This sets the Authorization header to "Bearer {token}"
     * @param token OAuth Bearer token
     */
    public void setBearerToken(String token)
    {
        if (token != null && !token.isEmpty())
            setAuthorizationHeader("Bearer " + token);
        else
            authorizationHeader = null;
    }
    
    
    /**
     * Gets the OAuth Bearer token from the Authorization header
     * @return Bearer token or null if not set or not a Bearer token
     */
    public String getBearerToken()
    {
        if (authorizationHeader == null)
            return null;
        
        if (authorizationHeader.startsWith("Bearer ") || authorizationHeader.startsWith("bearer "))
            return authorizationHeader.substring(7).trim();
        
        return null;
    }
    
    
    /**
     * Sets Basic Authentication credentials (convenience method)
     * @param username username
     * @param password password
     */
    public void setBasicAuth(String username, String password)
    {
        if (username != null && password != null)
        {
            String credentials = username + ":" + password;
            String encoded = new String(java.util.Base64.getEncoder().encode(credentials.getBytes()));
            setAuthorizationHeader("Basic " + encoded);
        }
        else
            authorizationHeader = null;
    }
}
