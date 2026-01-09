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

import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.IOException;


/**
 * <p>
 * New implementation of XML data writer with better efficiency since the 
 * write tree is pre-computed during init instead of being re-evaluated
 * while iterating through the component tree.
 * </p>
 *
 * @author Ashley Poteau
 * @since Oct 31, 2025
 */
public class CotDataWriter extends XmlDataWriter {
    static final String COT_ERROR = "Error writing COT XML stream for ";
    
    @Override
    public void startStream(boolean addWrapper) throws IOException {
        try {
            if (xmlWriter == null) {
                throw new IllegalStateException("XMLStreamWriter not initialized. Call setOutput() first.");
            }
            // Start the XML document
            xmlWriter.writeStartDocument();
            // Don't write wrapper element for COT - we'll write <event> directly
        } catch (XMLStreamException e) {
            throw new IOException(e.getMessage(), e.getCause());
        }
    }
    
    /**
     * Public method to write a start element (exposes protected method from XmlDataWriter)
     */
    public void writeCotStartElement(String localName) throws XMLStreamException {
        if (xmlWriter == null) {
            throw new IllegalStateException("XMLStreamWriter not initialized. Call setOutput() first.");
        }
        writeStartElement(localName);
    }
    
    /**
     * Public method to write an attribute (exposes protected xmlWriter from parent)
     */
    public void writeCotAttribute(String localName, String value) throws XMLStreamException {
        if (xmlWriter == null) {
            throw new IllegalStateException("XMLStreamWriter not initialized. Call setOutput() first.");
        }
        xmlWriter.writeAttribute(localName, value);
    }
    
    /**
     * Public method to write characters (exposes protected xmlWriter from parent)
     */
    public void writeCotCharacters(String text) throws XMLStreamException {
        if (xmlWriter == null) {
            throw new IllegalStateException("XMLStreamWriter not initialized. Call setOutput() first.");
        }
        xmlWriter.writeCharacters(text);
    }
    
    /**
     * Public method to write end element (exposes protected xmlWriter from parent)
     */
    public void writeCotEndElement() throws XMLStreamException {
        if (xmlWriter == null) {
            throw new IllegalStateException("XMLStreamWriter not initialized. Call setOutput() first.");
        }
        xmlWriter.writeEndElement();
    }
    
    /**
     * Gets the underlying XMLStreamWriter for advanced operations
     */
    public XMLStreamWriter getXmlWriter() {
        return xmlWriter;
    }

}
