/***************************** BEGIN LICENSE BLOCK ***************************

The contents of this file are subject to the Mozilla Public License, v. 2.0.
If a copy of the MPL was not distributed with this file, You can obtain one
at http://mozilla.org/MPL/2.0/.

Software distributed under the License is distributed on an "AS IS" basis,
WITHOUT WARRANTY OF ANY KIND, either express or implied. See the License
for the specific language governing rights and limitations under the License.
 
Copyright (C) 2012-2015 Sensia Software LLC. All Rights Reserved.
 
******************************* END LICENSE BLOCK ***************************/

package org.vast.swe.fast;

import net.opengis.swe.v20.*;
import org.vast.util.DateTimeFormat;
import org.vast.util.ReaderException;

import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import java.io.IOException;

/**
 * <p>
 * COT (Cursor on Target) XML data parser that extends XmlDataParser
 * for parsing COT format XML events into SWE data structures.
 * </p>
 * <p>
 * This implementation adds support for reading COT XML attributes (e.g., 
 * &lt;event version="2.0" uid="..." time="..."&gt;) in addition to element text content.
 * </p>
 * <p>
 * <b>Usage:</b> When creating SWE structures for COT parsing, use field names that 
 * match COT attribute names. The parser will automatically read attributes when 
 * the element name matches known COT elements (event, point).
 * </p>
 *
 * @author Ashley Poteau
 * @since Dec 2, 2025
 */
public class CotDataReader extends XmlDataParser
{
    // Set of COT element names that use attributes instead of child elements
    private static final java.util.Set<String> COT_ATTRIBUTE_ELEMENTS = 
        java.util.Set.of("event", "point");
    
    /**
     * Custom attribute reader for string values from XML attributes
     */
    protected class AttributeStringReader extends ValueReader {
        String attrName;
        
        public AttributeStringReader(String eltName, String attrName) {
            this.eltName = eltName;
            this.attrName = attrName;
        }
        
        @Override
        public void readValue(DataBlock data, int index) throws IOException {
            try {
                String value = xmlStreamReader.getAttributeValue(null, attrName);
                if (value == null) {
                    // Fallback to element text if attribute not found
                    value = xmlStreamReader.getElementText();
                }
                data.setStringValue(index, value != null ? value : "");
            } catch (XMLStreamException e) {
                throw new IOException("Error reading attribute '" + attrName + "' from element '" + eltName + "'", e);
            }
        }
    }
    
    /**
     * Custom attribute reader for double values from XML attributes
     */
    protected class AttributeDoubleReader extends ValueReader {
        String attrName;
        
        public AttributeDoubleReader(String eltName, String attrName) {
            this.eltName = eltName;
            this.attrName = attrName;
        }
        
        @Override
        public void readValue(DataBlock data, int index) throws IOException {
            try {
                String attrValue = xmlStreamReader.getAttributeValue(null, attrName);
                double val;
                if (attrValue != null) {
                    val = Double.parseDouble(attrValue);
                } else {
                    // Fallback to element text
                    val = xmlStreamReader.getElementAsDouble();
                }
                data.setDoubleValue(index, val);
            } catch (XMLStreamException | NumberFormatException e) {
                throw new IOException("Error reading attribute '" + attrName + "' from element '" + eltName + "'", e);
            }
        }
    }
    
    /**
     * Custom attribute reader for ISO datetime values from XML attributes
     */
    protected class AttributeIsoDateTimeReader extends ValueReader {
        String attrName;
        DateTimeFormat timeFormat = new DateTimeFormat();
        
        public AttributeIsoDateTimeReader(String eltName, String attrName) {
            this.eltName = eltName;
            this.attrName = attrName;
        }
        
        @Override
        public void readValue(DataBlock data, int index) throws IOException {
            try {
                String attrValue = xmlStreamReader.getAttributeValue(null, attrName);
                double val;
                if (attrValue != null) {
                    val = timeFormat.parseIso(attrValue);
                } else {
                    // Fallback to element text
                    String str = xmlStreamReader.getElementText();
                    if ("NaN".equals(str))
                        val = Double.NaN;
                    else if ("+INF".equals(str) || "INF".equals(str))
                        val = Double.POSITIVE_INFINITY;
                    else if ("-INF".equals(str))
                        val = Double.NEGATIVE_INFINITY;
                    else
                        val = timeFormat.parseIso(str);
                }
                data.setDoubleValue(index, val);
            } catch (Exception e) {
                throw new IOException("Error reading attribute '" + attrName + "' from element '" + eltName + "'", e);
            }
        }
    }
    
    /**
     * Custom RecordReader for COT elements that reads attributes
     */
    protected class CotRecordReader extends RecordReader {
        public CotRecordReader(String eltName) {
            super(eltName);
        }
        
        @Override
        public int process(DataBlock data, int index) throws IOException {
            try {
                // Check if this is a COT element that uses attributes
                boolean isCotAttributeElement = COT_ATTRIBUTE_ELEMENTS.contains(eltName);
                
                if (isCotAttributeElement) {
                    // For COT elements, read attributes directly from the start element
                    // The reader should already be positioned at START_ELEMENT
                    if (xmlStreamReader.getEventType() != XMLStreamConstants.START_ELEMENT) {
                        // Advance to START_ELEMENT if not already there
                        while (xmlStreamReader.hasNext() && 
                               xmlStreamReader.getEventType() != XMLStreamConstants.START_ELEMENT) {
                            xmlStreamReader.next();
                        }
                    }
                    
                    // Process each field - they should map to attributes
                    for (DataBlockProcessor.AtomProcessor p : fieldProcessors) {
                        if (p.isEnabled()) {
                            // For COT attribute elements, process directly without advancing
                            index = p.process(data, index);
                        }
                    }
                    
                    // Advance past the element (including any child elements)
                    while (xmlStreamReader.hasNext()) {
                        int eventType = xmlStreamReader.next();
                        if (eventType == XMLStreamConstants.END_ELEMENT && 
                            xmlStreamReader.getLocalName().equals(eltName)) {
                            break;
                        }
                    }
                } else {
                    // For non-COT elements, use standard element-based parsing
                    return super.process(data, index);
                }
                
                return index;
            } catch (XMLStreamException e) {
                throw new IOException("Error processing COT record element '" + eltName + "'", e);
            }
        }
    }
    
    /**
     * Override visit methods to use attribute readers for COT-specific fields
     */
    @Override
    public void visit(Category comp) {
        // For COT, category fields often come from attributes
        // Check if we're in a COT attribute context
        String eltName = comp.getName();
        if (shouldUseAttributeReader(eltName)) {
            addToProcessorTree(new AttributeStringReader(eltName, eltName));
        } else {
            addToProcessorTree(new StringReader(eltName));
        }
    }
    
    @Override
    public void visit(Text comp) {
        String eltName = comp.getName();
        if (shouldUseAttributeReader(eltName)) {
            addToProcessorTree(new AttributeStringReader(eltName, eltName));
        } else {
            addToProcessorTree(new StringReader(eltName));
        }
    }
    
    @Override
    public void visit(Quantity comp) {
        String eltName = comp.getName();
        if (shouldUseAttributeReader(eltName)) {
            addToProcessorTree(new AttributeDoubleReader(eltName, eltName));
        } else {
            addToProcessorTree(new DoubleReader(eltName));
        }
    }
    
    @Override
    public void visit(Time comp) {
        String eltName = comp.getName();
        if (shouldUseAttributeReader(eltName)) {
            if (comp.isIsoTime()) {
                addToProcessorTree(new AttributeIsoDateTimeReader(eltName, eltName));
            } else {
                addToProcessorTree(new AttributeDoubleReader(eltName, eltName));
            }
        } else {
            if (!comp.isIsoTime()) {
                addToProcessorTree(new DoubleReader(eltName));
            } else {
                addToProcessorTree(new IsoDateTimeReader(eltName));
            }
        }
    }
    
    @Override
    protected DataBlockProcessor.RecordProcessor getRecordProcessor(DataRecord dataRecord) {
        String eltName = dataRecord.getName();
        // Use COT-specific record reader for known COT elements
        if (COT_ATTRIBUTE_ELEMENTS.contains(eltName)) {
            return new CotRecordReader(eltName);
        }
        return super.getRecordProcessor(dataRecord);
    }
    
    /**
     * Determines if attribute reader should be used based on field name and context.
     * For COT format, common attribute names are: version, uid, type, time, start, stale, 
     * how, lat, lon, hae, ce, le
     */
    private boolean shouldUseAttributeReader(String fieldName) {
        // Common COT attribute names
        java.util.Set<String> cotAttributeNames = java.util.Set.of(
            "version", "uid", "type", "time", "start", "stale", "how",
            "lat", "lon", "hae", "ce", "le", "start-time", "stale-time"
        );
        return cotAttributeNames.contains(fieldName);
    }
}
