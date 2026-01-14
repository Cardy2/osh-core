/***************************** BEGIN LICENSE BLOCK ***************************

The contents of this file are subject to the Mozilla Public License, v. 2.0.
If a copy of the MPL was not distributed with this file, You can obtain one
at http://mozilla.org/MPL/2.0/.

Software distributed under the License is distributed on an "AS IS" basis,
WITHOUT WARRANTY OF ANY KIND, either express or implied. See the License
for the specific language governing rights and limitations under the License.
 
Copyright (C) 2020 Sensia Software LLC. All Rights Reserved.
 
******************************* END LICENSE BLOCK ***************************/

package org.sensorhub.impl.service.consys.resource;

import org.sensorhub.api.common.IdEncoders;
import org.vast.swe.fast.CotDataReader;
import org.vast.swe.fast.CotDataWriter;

import javax.xml.stream.XMLStreamException;
import java.io.*;
import java.util.Collection;
import java.util.Set;


/**
 * <p>
 * Base class for all COT XML resource formatters.
 * Uses CotDataWriter (extends XmlDataWriter/AbstractDataWriter) and 
 * CotDataReader (extends XmlDataParser) for COT format support.
 * </p>
 * 
 * @param <K> Resource Key
 * @param <V> Resource Object
 *
 * @author Ashley Poteau
 * @since Dec 3, 2025
 */
public abstract class ResourceBindingCotXml<K, V> extends ResourceBinding<K, V>
{
    public static final String INVALID_XML_ERROR_MSG = "Invalid XML: ";
    public static final String MISSING_PROP_ERROR_MSG = "Missing property: ";

    protected final CotDataReader cotReader;
    protected final CotDataWriter cotWriter;

    protected boolean isCollection;

    Set<String> excludedProps;
    Set<String> includedProps;

    protected ResourceBindingCotXml(RequestContext ctx, IdEncoders idEncoders, boolean forReading) throws IOException
    {
        super(ctx, idEncoders);
        
        try
        {
            if (forReading)
            {
                var is = new BufferedInputStream(ctx.getInputStream());
                cotReader = getCotReader(is);
                cotWriter = null;
            }
            else
            {
                var os = ctx.getOutputStream();
                cotWriter = getCotWriter(os, null);
                cotReader = null;
            }
        }
        catch (Exception e)
        {
            throw new IOException("Error initializing COT XML bindings", e);
        }
    }

    public abstract V deserialize(CotDataReader xmlReader) throws IOException;
    public abstract void serialize(K key, V res, boolean showLinks, CotDataWriter xmlWriter) throws IOException, XMLStreamException;


    protected CotDataReader getCotReader(InputStream is) throws IOException
    {
        CotDataReader reader = new CotDataReader();
        reader.setDataEncoding(new org.vast.data.XMLEncodingImpl());
        reader.setInput(is);
        return reader;
    }

    protected CotDataWriter getCotWriter(OutputStream os, PropertyFilter propFilter) throws IOException
    {
        try {
            CotDataWriter writer = new CotDataWriter();
            writer.setDataEncoding(new org.vast.data.XMLEncodingImpl());
            writer.setOutput(os);
            if (propFilter != null) {
                this.excludedProps = propFilter.getExcludedProps();
                this.includedProps = propFilter.getIncludedProps();
            }
            return writer;
        } catch (Exception e) {
            throw new IOException("Error creating COT writer", e);
        }
    }


    @Override
    public V deserialize() throws IOException
    {
        if (cotReader == null) {
            throw new IllegalStateException("Cannot deserialize: COT reader not initialized");
        }
        return deserialize(cotReader);
    }

    @Override
    public void serialize(K key, V res, boolean showLinks) throws IOException, XMLStreamException {
        if (cotWriter == null) {
            throw new IllegalStateException("Cannot serialize: COT writer not initialized");
        }
        serialize(key, res, showLinks, cotWriter);
    }

    @Override
    public void startCollection() throws IOException, XMLStreamException {
        isCollection = true;
        if (cotWriter != null) {
            cotWriter.startStream(true);
        }
    }

    @Override
    public void endCollection(Collection<ResourceLink> links) throws IOException, XMLStreamException {
        if (cotWriter != null) {
            cotWriter.endStream();
            cotWriter.flush();
        }
    }

    protected String getItemsPropertyName()
    {
        return "items";
    }

}