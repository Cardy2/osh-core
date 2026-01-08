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

import javax.xml.namespace.NamespaceContext;
import javax.xml.namespace.QName;
import javax.xml.stream.Location;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;
import java.io.Reader;
import java.util.Objects;


/**
 * <p>
 * COT (Cursor on Target) XML data reader that implements XMLStreamReader
 * for reading COT format XML events. This reader wraps an underlying XMLStreamReader
 * and delegates all XML reading operations to it.
 * </p>
 *
 * @author Ashley Poteau
 * @since Dec 2, 2025
 */
public class CotDataReader implements XMLStreamReader {
    static final String COT_ERROR = "Error reading XML stream for ";
    private final XMLStreamReader xmlReader;

    /**
     * Creates a new CotDataReader that wraps the given XMLStreamReader
     * @param xmlReader the underlying XMLStreamReader to delegate to
     */
    public CotDataReader(XMLStreamReader xmlReader) {
        this.xmlReader = Objects.requireNonNull(xmlReader, "xmlReader cannot be null");
    }

    /**
     * Creates a new CotDataReader for the given Reader
     * @param in the Reader to read from
     * @throws XMLStreamException if there's an error creating the XMLStreamReader
     */
    public CotDataReader(Reader in) throws XMLStreamException {
        Objects.requireNonNull(in, "in cannot be null");
        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
        this.xmlReader = factory.createXMLStreamReader(in);
    }

    /**
     * Creates a new CotDataReader for the given InputStream
     * @param is the InputStream to read from
     * @throws XMLStreamException if there's an error creating the XMLStreamReader
     */
    public CotDataReader(InputStream is) throws XMLStreamException {
        Objects.requireNonNull(is, "is cannot be null");
        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
        this.xmlReader = factory.createXMLStreamReader(is);
    }
    
    @Override
    public Object getProperty(String name) throws IllegalArgumentException {
        return xmlReader.getProperty(name);
    }

    @Override
    public int next() throws XMLStreamException {
        return xmlReader.next();
    }

    @Override
    public void require(int type, String namespaceURI, String localName) throws XMLStreamException {
        xmlReader.require(type, namespaceURI, localName);
    }

    @Override
    public String getElementText() throws XMLStreamException {
        return xmlReader.getElementText();
    }

    @Override
    public int nextTag() throws XMLStreamException {
        return xmlReader.nextTag();
    }

    @Override
    public boolean hasNext() throws XMLStreamException {
        return xmlReader.hasNext();
    }

    @Override
    public void close() throws XMLStreamException {
        xmlReader.close();
    }

    @Override
    public String getNamespaceURI(String prefix) {
        return xmlReader.getNamespaceURI(prefix);
    }

    @Override
    public boolean isStartElement() {
        return xmlReader.isStartElement();
    }

    @Override
    public boolean isEndElement() {
        return xmlReader.isEndElement();
    }

    @Override
    public boolean isCharacters() {
        return xmlReader.isCharacters();
    }

    @Override
    public boolean isWhiteSpace() {
        return xmlReader.isWhiteSpace();
    }

    @Override
    public String getAttributeValue(String namespaceURI, String localName) {
        return xmlReader.getAttributeValue(namespaceURI, localName);
    }

    @Override
    public int getAttributeCount() {
        return xmlReader.getAttributeCount();
    }

    @Override
    public QName getAttributeName(int index) {
        return xmlReader.getAttributeName(index);
    }

    @Override
    public String getAttributeNamespace(int index) {
        return xmlReader.getAttributeNamespace(index);
    }

    @Override
    public String getAttributeLocalName(int index) {
        return xmlReader.getAttributeLocalName(index);
    }

    @Override
    public String getAttributePrefix(int index) {
        return xmlReader.getAttributePrefix(index);
    }

    @Override
    public String getAttributeType(int index) {
        return xmlReader.getAttributeType(index);
    }

    @Override
    public String getAttributeValue(int index) {
        return xmlReader.getAttributeValue(index);
    }

    @Override
    public boolean isAttributeSpecified(int index) {
        return xmlReader.isAttributeSpecified(index);
    }

    @Override
    public int getNamespaceCount() {
        return xmlReader.getNamespaceCount();
    }

    @Override
    public String getNamespacePrefix(int index) {
        return xmlReader.getNamespacePrefix(index);
    }

    @Override
    public String getNamespaceURI(int index) {
        return xmlReader.getNamespaceURI(index);
    }

    @Override
    public NamespaceContext getNamespaceContext() {
        return xmlReader.getNamespaceContext();
    }

    @Override
    public int getEventType() {
        return xmlReader.getEventType();
    }

    @Override
    public String getText() {
        return xmlReader.getText();
    }

    @Override
    public char[] getTextCharacters() {
        return xmlReader.getTextCharacters();
    }

    @Override
    public int getTextCharacters(int sourceStart, char[] target, int targetStart, int length) throws XMLStreamException {
        return xmlReader.getTextCharacters(sourceStart, target, targetStart, length);
    }

    @Override
    public int getTextStart() {
        return xmlReader.getTextStart();
    }

    @Override
    public int getTextLength() {
        return xmlReader.getTextLength();
    }

    @Override
    public String getEncoding() {
        return xmlReader.getEncoding();
    }

    @Override
    public boolean hasText() {
        return xmlReader.hasText();
    }

    @Override
    public Location getLocation() {
        return xmlReader.getLocation();
    }

    @Override
    public QName getName() {
        return xmlReader.getName();
    }

    @Override
    public String getLocalName() {
        return xmlReader.getLocalName();
    }

    @Override
    public boolean hasName() {
        return xmlReader.hasName();
    }

    @Override
    public String getNamespaceURI() {
        return xmlReader.getNamespaceURI();
    }

    @Override
    public String getPrefix() {
        return xmlReader.getPrefix();
    }

    @Override
    public String getVersion() {
        return xmlReader.getVersion();
    }

    @Override
    public boolean isStandalone() {
        return xmlReader.isStandalone();
    }

    @Override
    public boolean standaloneSet() {
        return xmlReader.standaloneSet();
    }

    @Override
    public String getCharacterEncodingScheme() {
        return xmlReader.getCharacterEncodingScheme();
    }

    @Override
    public String getPITarget() {
        return xmlReader.getPITarget();
    }

    @Override
    public String getPIData() {
        return xmlReader.getPIData();
    }

    /**
     * Gets the underlying XMLStreamReader
     * @return the wrapped XMLStreamReader
     */
    public XMLStreamReader getXmlReader() {
        return xmlReader;
    }
}
