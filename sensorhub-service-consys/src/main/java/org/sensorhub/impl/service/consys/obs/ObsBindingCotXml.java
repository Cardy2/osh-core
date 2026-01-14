/***************************** BEGIN LICENSE BLOCK ***************************

The contents of this file are subject to the Mozilla Public License, v. 2.0.
If a copy of the MPL was not distributed with this file, You can obtain one
at http://mozilla.org/MPL/2.0/.

Software distributed under the License is distributed on an "AS IS" basis,
WITHOUT WARRANTY OF ANY KIND, either express or implied. See the License
for the specific language governing rights and limitations under the License.
 
Copyright (C) 2020 Sensia Software LLC. All Rights Reserved.
 
******************************* END LICENSE BLOCK ***************************/

package org.sensorhub.impl.service.consys.obs;

import com.google.common.collect.Sets;
import net.opengis.swe.v20.*;
import net.opengis.swe.v20.Vector;
import org.locationtech.jts.geom.Location;
import org.sensorhub.api.common.BigId;
import org.sensorhub.api.common.IdEncoders;
import org.sensorhub.api.data.*;
import org.sensorhub.api.datastore.feature.IFoiStore;
import org.sensorhub.api.datastore.obs.DataStreamKey;
import org.sensorhub.api.datastore.obs.IObsStore;
import org.sensorhub.impl.service.consys.ResourceParseException;
import org.sensorhub.impl.service.consys.obs.ObsHandler.ObsHandlerContextData;
import org.sensorhub.impl.service.consys.resource.*;
import org.sensorhub.utils.SWEDataUtils;
import org.vast.data.*;
import org.vast.swe.SWEConstants;
import org.vast.swe.SWEHelper;
import org.vast.swe.ScalarIndexer;
import org.vast.swe.fast.*;
import org.vast.swe.helper.GeoPosHelper;
import org.vast.xml.DOMHelper;

import javax.xml.crypto.Data;
import javax.xml.stream.XMLStreamException;

import org.vast.swe.helper.CoTHelper;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;

import static org.sensorhub.impl.service.consys.SWECommonUtils.OM_COMPONENTS_FILTER;


public class ObsBindingCotXml extends ResourceBindingCotXml<BigId, IObsData>
{
    ObsHandlerContextData contextData;
    IObsStore obsStore;
    CotDataReader resultReader;
    Map<BigId, AbstractDataWriter> resultWriters;
    DOMHelper dom;
    ScalarIndexer timeStampIndexer;
    protected DataRecord dataStruct;
    DataEncoding dataEncoding;


    private static final Set<String> LOCATION_DEFINITIONS = Sets.newHashSet(
            SWEConstants.DEF_SENSOR_LOC,
            SWEConstants.DEF_PLATFORM_LOC,
            SWEConstants.DEF_SAMPLING_LOC,
            GeoPosHelper.DEF_LOCATION
    );

    protected ObsBindingCotXml(RequestContext ctx, IdEncoders idEncoders, boolean forReading, IObsStore obsStore) throws IOException, XMLStreamException {
        super(ctx, idEncoders, forReading);
        this.contextData = (ObsHandlerContextData)ctx.getData();
        this.obsStore = obsStore;

        dom = new DOMHelper();

        if (forReading)
        {
            var inputStream = ctx.getInputStream();
            resultReader = getSweCommonParser(contextData.dsInfo, inputStream);
            resultReader.setRenewDataBlock(true);
            timeStampIndexer = SWEDataUtils.getTimeStampIndexer(contextData.dsInfo.getRecordStructure());

        }
        else
        {
            this.resultWriters = new HashMap<>();

//             init result writer only in case of single datastream
//             otherwise we'll do it later
            if (contextData != null && contextData.dsInfo != null)
            {
                var os = ctx.getOutputStream();
                var resultWriter = getSweCommonWriter(contextData.dsInfo, os);
                resultWriters.put(ctx.getParentID(), resultWriter);
            }
        }
    }

    @Override
    public IObsData deserialize(CotDataReader xmlReader) throws IOException {
        var obs = new ObsData.Builder()
                .withDataStream(contextData.dsID);

        CAKEHelper fac = new CAKEHelper();

        dataStruct = fac.createRecord()
//                .name(getName())
                .name("event")
                .definition(SWEHelper.getPropertyUri("tak-event"))
                .addField("time", fac.createPrecisionTimeStamp())
                .addField("version", fac.createCoTVersion())
                .addField("uid", fac.createUID())
                .addField("type", fac.createType())
                .addField("description", fac.createDescription())
                .addField("root-type", fac.createRootType())
                .addField("affiliation", fac.createAffiliation())
                .addField("domain", fac.createDomain())
                .addField("icon-ref", fac.createIconRef())
                .addField("start-time", fac.createStartTime())
                .addField("stale-time", fac.createStaleTime())
                .addField("how", fac.createHow())
                .addField("how-description", fac.createHowDescription())
                .addField("location", fac.newLocationVectorLLA(SWEHelper.getPropertyUri("location")))
                .addField("ce", fac.createCE())
                .addField("le", fac.createLE())
                .addField("detail-string", fac.createDetailString())
                .build();

        dataEncoding = new TextEncodingImpl(",", "\n");

//        CoTHelper fac = new CoTHelper();
//
//        dataRec = (DataRecord) fac.createRecord()
//                .label("<event>")
//                .addField("version", fac.createCoTVersion())
//                .addField("type", fac.createType())
//                .addField("uid", fac.createUID());
//                .addField("time", fac.createPrecisionTimeStamp())
//                .addField("start-time", fac.createStartTime())
//                .addField("stale-time", fac.createStaleTime())
//                .addField("how", fac.createHow())
//                .label("</event>")
//                .label("<point>")
//                .addField("lat", fac.createLatitude())
//                .addField("lon", fac.createLongitude())
//                .addField("ce", fac.createCE())
//                // hae here?.....
//                .addField("le", fac.createLE())
//                .label("</point>")
//                .label("<detail>")
//                // <track course="0" speed="0"/>
//                .label("<remarks>")
////                .addField("source", fac.createRmkSrc())
//                .addField("time", fac.createPrecisionTimeStamp())
//                .label("</remarks>")
//                .label("</detail>");
//        try{
//        cotReader.setDataComponents(cotRecord);
//        cotReader.setDataComponentFilter(OM_COMPONENTS_FILTER);
        try {
            // Configure the reader with the COT data structure
            xmlReader.setDataEncoding(new XMLEncodingImpl());
            xmlReader.setDataComponents(dataStruct);
            xmlReader.setDataComponentFilter(OM_COMPONENTS_FILTER);

            // Parse the COT XML structure into a DataBlock
            DataBlock dataBlock = xmlReader.parseNextBlock();
            if (dataBlock != null) {
                obs.withResult(dataBlock);
            }

            // Note: In a full implementation, you would also parse:
            // - COT event attributes (uid, type, time, start, stale, how) -> observation metadata
            // - COT point attributes (lat, lon, hae, ce, le) -> location components
            // - COT detail content -> result data components
            // For now, this uses the SWE data structure mapping approach
        }
        catch (DateTimeParseException e)
        {
            throw new ResourceParseException(INVALID_XML_ERROR_MSG + "Invalid ISO8601 date/time");
        }
        catch (Exception e)
        {
            throw new ResourceParseException(INVALID_XML_ERROR_MSG + e.getMessage());
        }

        if (contextData.foiId != null && contextData.foiId != BigId.NONE)
            obs.withFoi(contextData.foiId);

        var newObs = obs.build();

        // set timestamp in result data if present in schema
        if (timeStampIndexer != null)
        {
            var phenomenonTimeIdx = timeStampIndexer.getDataIndex(newObs.getResult());
            newObs.getResult().setDoubleValue(phenomenonTimeIdx, newObs.getPhenomenonTime().toEpochMilli() / 1000.0);
        }
//        return obs.build();
        return newObs;
    }

    @Override
    public void serialize(BigId key, IObsData obs, boolean showLinks, CotDataWriter cotWriter) throws IOException, XMLStreamException {

        var dataStream = this.obsStore.getDataStreams().get(new DataStreamKey(obs.getDataStreamID()));
        var obsId = idEncoders.getObsIdEncoder().encodeID(key);
        var obsName = dataStream.getOutputName();

        var recordStruct = ((DataRecordImpl) dataStream.getRecordStructure()).getFieldList();
        var resultBlock = ((DataBlockMixed) obs.getResult()).getUnderlyingObject();

        // Extract field values from resultBlock into a map for easy lookup
        Map<String, Object> fieldValues = new HashMap<>();
        Map<String, String> locationValues = new HashMap<>();
        Map<String, OffsetDateTime> dateFields = new HashMap<>();
        Set<DataComponent> locationComponents = new HashSet<>();

        
        for (int i = 0; i < recordStruct.size() && i < resultBlock.length; i++) {
            String fieldName = recordStruct.get(i).getName();
            AbstractDataBlock fieldBlock = resultBlock[i];
            
            if (fieldBlock != null) {
                // Check if it's a date/time field
                var component = dataStream.getRecordStructure().getComponent(i);

                if (component instanceof Vector) {
//                    if (LOCATION_DEFINITIONS.contains(component.getDefinition())){
                    var locationBlock = ((DataBlockMixed) fieldBlock.getUnderlyingObject());
                    if (locationBlock != null && locationBlock.getAtomCount() >= 2) {
                        var latName = component.getComponent(0).getName();
                        var latValue = locationBlock.getStringValue(0);
                        locationValues.put(latName, latValue);

                        var lonName = component.getComponent(1).getName();
                        var lonValue = locationBlock.getStringValue(1);
                        locationValues.put(lonName, lonValue);

                        if (locationBlock.getAtomCount() >= 3) {
                            var haeName = component.getComponent(2).getName();
                            var haeValue = locationBlock.getStringValue(2);
                            locationValues.put(haeName, haeValue);
                        }
                    }

                }
                else if (component instanceof Time) {
                    try {
                        OffsetDateTime dateTime = fieldBlock.getDateTime();
                        dateFields.put(fieldName, dateTime);
                        fieldValues.put(fieldName, dateTime);
                    } catch (Exception e) {
                        // Not a date field, treat as string
                        fieldValues.put(fieldName, fieldBlock.getStringValue());
                    }
                } else {
                    fieldValues.put(fieldName, fieldBlock.getStringValue());
                }
            }
        }

        // Extract location data
//        Set<Integer> locationComponents = new HashSet<>();
//        for (int i = 0; i < dataStream.getRecordStructure().getComponentCount(); i++) {
//            var component = dataStream.getRecordStructure().getComponent(i);
//            if (LOCATION_DEFINITIONS.contains(component.getDefinition())) {
//                locationComponents.add(i);
//            }
//        }

        double latitude = 0.0;
        double longitude = 0.0;
        double hae = 0.0;
        double ce = 0.0;
        double le = 0.0;

//        for (int location : locationComponents) {
//            var locationDataBlock = ((DataBlockMixed) obs.getResult()).getUnderlyingObject();
//            if (locationDataBlock != null && locationDataBlock.getAtomCount() >= 2) {
//                latitude = locationDataBlock.getDoubleValue(0);
//                longitude = locationDataBlock.getDoubleValue(1);
//                if (locationDataBlock.getAtomCount() >= 3) {
//                    hae = locationDataBlock.getDoubleValue(2);
//                }
//            }
//        }

        // Extract CE and LE if available
        if (fieldValues.containsKey("ce")) {
            try {
                ce = Double.parseDouble(fieldValues.get("ce").toString());
            } catch (Exception e) {
                // Use default
            }
        }
        if (fieldValues.containsKey("le")) {
            try {
                le = Double.parseDouble(fieldValues.get("le").toString());
            } catch (Exception e) {
                // Use default
            }
        }

        // Format date/time values
        org.vast.util.DateTimeFormat timeFormat = new org.vast.util.DateTimeFormat();

        // Start COT document
        cotWriter.startStream(false);
        
        // Write <event> element with attributes
        cotWriter.writeCotStartElement("event");
        
        // Write event attributes
        String version = fieldValues.getOrDefault("version", "1").toString();
        String type = fieldValues.getOrDefault("type", "a-f-G-U-U-M-R-G").toString();
        String uid = fieldValues.getOrDefault("uid", obsId).toString();
        OffsetDateTime time = dateFields.getOrDefault("time", obs.getPhenomenonTime() != null ? 
            OffsetDateTime.ofInstant(obs.getPhenomenonTime(), java.time.ZoneOffset.UTC) : OffsetDateTime.now());
        OffsetDateTime start = dateFields.getOrDefault("start", dateFields.getOrDefault("start-time", time));
        OffsetDateTime stale = dateFields.getOrDefault("stale", dateFields.getOrDefault("stale-time", time.plusHours(1)));
        String how = fieldValues.getOrDefault("how", "m-g").toString();
        
        cotWriter.writeCotAttribute("version", version);
        cotWriter.writeCotAttribute("type", type);
        cotWriter.writeCotAttribute("uid", uid);
        cotWriter.writeCotAttribute("time", time != null ? timeFormat.formatIso(time.toEpochSecond() + time.getNano() / 1e9, 0) : "");
        cotWriter.writeCotAttribute("start", start != null ? timeFormat.formatIso(start.toEpochSecond() + start.getNano() / 1e9, 0) : "");
        cotWriter.writeCotAttribute("stale", stale != null ? timeFormat.formatIso(stale.toEpochSecond() + stale.getNano() / 1e9, 0) : "");
        cotWriter.writeCotAttribute("how", how);
        
        // Write <detail> element
        cotWriter.writeCotStartElement("detail");
        
        // Write <track> element with attributes
        double course = 0.0;
        double speed = 0.0;
        if (fieldValues.containsKey("course")) {
            try {
                course = Double.parseDouble(fieldValues.get("course").toString());
            } catch (Exception e) {
                // Use default
            }
        }
        if (fieldValues.containsKey("speed")) {
            try {
                speed = Double.parseDouble(fieldValues.get("speed").toString());
            } catch (Exception e) {
                // Use default
            }
        }
        
        cotWriter.writeCotStartElement("track");
        cotWriter.writeCotAttribute("course", String.valueOf(course));
        cotWriter.writeCotAttribute("speed", String.valueOf(speed));
        cotWriter.writeCotEndElement(); // </track>
        
        // Write <remarks> element with attributes and text content
        String source = fieldValues.getOrDefault("source", fieldValues.getOrDefault("radar-serial-id", obsName != null ? obsName : "OpenSensorHub")).toString();
        String remarksTime = time != null ? timeFormat.formatIso(time.toEpochSecond() + time.getNano() / 1e9, 0) : "";
        
        cotWriter.writeCotStartElement("remarks");
        cotWriter.writeCotAttribute("source", source);
        cotWriter.writeCotAttribute("time", remarksTime);
        
        // Build remarks text content
        StringBuilder remarksText = new StringBuilder();
        remarksText.append("Radar Information:\n");
        remarksText.append("UUID: ").append(uid).append("\n");
        remarksText.append("Latitude: ").append(String.format("%.6f", latitude)).append("\n");
        remarksText.append("Longitude: ").append(String.format("%.6f", longitude)).append("\n");
        remarksText.append("Height (Meters): ").append(String.format("%.6f", hae)).append("\n");
        
        if (fieldValues.containsKey("name")) {
            remarksText.append("Name: ").append(fieldValues.get("name")).append("\n");
        } else if (fieldValues.containsKey("callsign")) {
            remarksText.append("Name: ").append(fieldValues.get("callsign")).append("\n");
        }
        
        if (fieldValues.containsKey("radar-serial-id")) {
            remarksText.append("Serial ID: ").append(fieldValues.get("radar-serial-id")).append("\n");
        } else if (fieldValues.containsKey("source")) {
            remarksText.append("Serial ID: ").append(fieldValues.get("source")).append("\n");
        }
        
        if (dateFields.containsKey("start") || dateFields.containsKey("start-time")) {
            remarksText.append("Time Found: ").append(start != null ? timeFormat.formatIso(start.toEpochSecond() + start.getNano() / 1e9, 0) : "").append("\n");
        }
        
        remarksText.append("\nGenerated by Crusader\n");
        remarksText.append("Marine Corps Software Factory");
        
        cotWriter.writeCotCharacters(remarksText.toString());
        cotWriter.writeCotEndElement(); // </remarks>
        
        cotWriter.writeCotEndElement(); // </detail>
        
        // Write <point> element with attributes
        cotWriter.writeCotStartElement("point");
        cotWriter.writeCotAttribute("lat", String.valueOf(latitude));
        cotWriter.writeCotAttribute("lon", String.valueOf(longitude));
        cotWriter.writeCotAttribute("hae", String.valueOf(hae));
        cotWriter.writeCotAttribute("ce", String.valueOf(ce));
        cotWriter.writeCotAttribute("le", String.valueOf(le));
        cotWriter.writeCotEndElement(); // </point>
        
        cotWriter.writeCotEndElement(); // </event>

        cotWriter.flush();


        //        for (int i = 0; i < recordStruct.size(); i++) {
////        for (int i = 0; i < dataStream.getRecordStructure().getComponentCount(); i++) {
//            var name = recordStruct.get(i).getName();
//            var definition = recordStruct.get(i).getDefinition();
//
////             var name = dataStream.getRecordStructure().getComponent(i).getName();
////            var definition = dataStream.getRecordStructure().getComponent(i).getDefinition();
//
//            if (Objects.equals(definition, SWEConstants.DEF_SAMPLING_TIME) && Objects.equals(name, "time")) {
//                var dataType = resultBlock[i].getDataType();
//                if (dataType == DataType.DOUBLE) {
//                    var timeResult = resultBlock[i].getDateTime();
//                    cotWriter.writeCotAttribute("time", timeResult.toString());
//                }
//            } else if (Objects.equals(definition, SWEHelper.getPropertyUri("cot-version")) && Objects.equals(name, "version")) {
//                var dataType = resultBlock[i].getDataType();
//                if (dataType == DataType.DOUBLE) {
//                    var versionResult = resultBlock[i].getStringValue();
//                    cotWriter.writeCotAttribute("version", versionResult);
//                }
//            } else if (Objects.equals(definition, SWEHelper.getPropertyUri("id")) && Objects.equals(name, "uid")) {
//                var dataType = resultBlock[i].getDataType();
//                if (dataType == DataType.UTF_STRING) {
//                    var uidResult = resultBlock[i].getStringValue();
//                    cotWriter.writeCotAttribute("uid", uidResult);
//                }
//            } else if (Objects.equals(definition, SWEHelper.getPropertyUri("cot-type")) && Objects.equals(name, "type")) {
//                var dataType = resultBlock[i].getDataType();
//                if (dataType == DataType.UTF_STRING) {
//                    var typeResult = resultBlock[i].getStringValue();
//                    cotWriter.writeCotAttribute("uid", typeResult);
//                }
//            }
//        }
//        var time = dataStream.getRecordStructure().getComponent(0);
//        cotWriter.visit((Time) time);
//        // Start COT document
//        cotWriter.startStream(false); // Don't add wrapper
//        // Write COT event element with attributes
//        cotWriter.writeCotStartElement("event");
//
//        int ii = 0;
//
//        for (AbstractDataBlock abstractResultBlock : resultBlock) {
//            String value = abstractResultBlock.getStringValue();
//            String fieldName = recordStruct.get(ii).getName();
//            OffsetDateTime timeResult = null;
//
//            switch (fieldName) {
//                case "time":
//                    timeResult = resultBlock[ii].getDateTime();
//                    cotWriter.writeCotAttribute("time", timeResult.toString());
//                    cotWriter.visit(resultBlock[ii].getDateTime());
//                    break;
//                case "version":
//                    cotWriter.writeCotAttribute("version", value);
//                    break;
//                case "uid":
//                    cotWriter.writeCotAttribute("uid", value);
//                    break;
//                case "type":
//                    cotWriter.writeCotAttribute("type", value);
//                    break;
//                case "description":
//                    cotWriter.writeCotAttribute("description", value);
//                    break;
//                case "atom":
//                    cotWriter.writeCotAttribute("atom", value);
//                    break;
//                case "root-type":
//                    cotWriter.writeCotAttribute("root-type", value);
//                    break;
//                case "affiliation":
//                    cotWriter.writeCotAttribute("affiliation", value);
//                    break;
//                case "domain":
//                    cotWriter.writeCotAttribute("domain", value);
//                    break;
//                case "icon-ref":
//                    cotWriter.writeCotAttribute("icon-ref", value);
//                    break;
//                case "time-detected":
//                    timeResult = resultBlock[ii].getDateTime();
//                    cotWriter.writeCotAttribute("time-detected", timeResult.toString());
//                    break;
//                case "stale-time":
//                    timeResult = resultBlock[ii].getDateTime();
//                    cotWriter.writeCotAttribute("stale-time", timeResult.toString());
//                    break;
//                case "how":
//                    cotWriter.writeCotAttribute("how", value);
//                    break;
//                default:
//                    // Handle other fields or skip
//                    break;
//            }
//            ii++;
//        }

//         Extract location data and write point element
//        Set<Integer> locationComponents = new HashSet<>();
//        for (int i = 0; i < dataStream.getRecordStructure().getComponentCount(); i++) {
//            var component = dataStream.getRecordStructure().getComponent(i);
//            if (LOCATION_DEFINITIONS.contains(component.getDefinition())) {
//                locationComponents.add(i);
//            }
//        }
//
//        double longitude = 0.0;
//        double latitude = 0.0;
//        double hae = 9999999.0;
//        double ce = 9999999.0;
//        double le = 9999999.0;
//
//        for (int index : locationComponents) {
//            var locationDataBlock = ((DataBlockMixed) obs.getResult()).getUnderlyingObject()[index];
//            if (locationDataBlock != null && locationDataBlock.getAtomCount() >= 2) {
//                latitude = locationDataBlock.getDoubleValue(0);
//                longitude = locationDataBlock.getDoubleValue(1);
//                if (locationDataBlock.getAtomCount() >= 3) {
//                    hae = locationDataBlock.getDoubleValue(2);
//                }
//            }
//        }
//
//        // Write point element
//        cotWriter.writeCotStartElement("point");
//        cotWriter.writeCotAttribute("lat", String.valueOf(latitude));
//        cotWriter.writeCotAttribute("lon", String.valueOf(longitude));
//        cotWriter.writeCotAttribute("hae", String.valueOf(hae));
//        cotWriter.writeCotAttribute("ce", String.valueOf(ce));
//        cotWriter.writeCotAttribute("le", String.valueOf(le));
//        cotWriter.writeCotEndElement(); // point
//
//        // Write detail element
//        cotWriter.writeCotStartElement("detail");
//
//        // Write remarks with source information
//        cotWriter.writeCotStartElement("remarks");
//        cotWriter.writeCotCharacters("Source: " + (obsName != null ? obsName : "OpenSensorHub"));
//        cotWriter.writeCotEndElement(); // remarks

        // Write result data using cotWriter - it extends XmlDataWriter so it can write SWE data as XML
        // Get or create result writer for this datastream and configure it
//        var resultWriter = resultWriters.computeIfAbsent(obs.getDataStreamID(),
//                k -> {
//                    try {
//                        // Create a new CotDataWriter configured for this datastream
//                        CotDataWriter writer = new CotDataWriter();
//                        writer.setDataEncoding(new XMLEncodingImpl());
//                        writer.setDataComponents(dataStream.getRecordStructure());
//                        writer.setDataComponentFilter(OM_COMPONENTS_FILTER);
//                        // Share the same XMLStreamWriter so it writes to the same output stream
//                        // This is a bit of a hack - we access the protected xmlWriter field
//                        // A better approach would be to add a method to set the XMLStreamWriter
//                        return writer;
//                    } catch (Exception e) {
//                        throw new RuntimeException(e);
//                    }
//                });

//             Write result data - CotDataWriter extends XmlDataWriter so it can write SWE data
        // The result data will be written as child XML elements inside detail
//            if (resultWriter instanceof CotDataWriter resultCotWriter) {
////                 Configure the writer to use the same XMLStreamWriter as cotWriter
////                 Since both extend XmlDataWriter, they both have the xmlWriter field
////                 We'll use cotWriter directly since it's already set up
//                cotWriter.setDataComponents(dataStream.getRecordStructure());
//                cotWriter.setDataComponentFilter(OM_COMPONENTS_FILTER);
//        resultWriter.write(obs.getResult());
//            }

//        <track>
//            <version>2.0</version>
//            <uid>901eb6f9-3e71-4713-85fb-578e0b8912b7</uid><
//            type>a-u-S</type>
//            <description>unknown SEA SURFACE TRACK</description>
//                <root-type>atom</root-type>
//                <affiliation>unknown</affiliation>
//                <domain>Sea Surface</domain>
//            <icon-ref>SUSP-----------</icon-ref>
//            <time-detected>2025-08-07T15:59:33Z</time-detected>
//            <stale-time>2025-08-07T17:11:46Z</stale-time>
//            <how>m-g</how>
//            <how-description>gps</how-description>
//            <location><lat>47.110118</lat><lon>-122.718192</lon><alt>0.0</alt></location>
//            <ce>0.0</ce>
//            <le>0.0</le>
//            <callsign>736</callsign>
//            <source>RD003220-0</source>
//            <track-quality>10</track-quality>
//            <course>157.586146</course>
//            <speed>0.679415</speed>
//            <size>80276.66</size>
//            <radar-serial-id>RD003220</radar-serial-id>
//            </track>
//        cotWriter.writeCotEndElement(); // detail
    }

    protected CotDataWriter getCotWriter(OutputStream os, PropertyFilter propFilter) throws IOException {
        return super.getCotWriter(os, propFilter);
    }

    protected AbstractDataWriter getSweCommonWriter(BigId dsID, OutputStream os) throws IOException {
        var dsInfo = obsStore.getDataStreams().get(new DataStreamKey(dsID));

        return getSweCommonWriter(dsInfo, os);
    }

    protected AbstractDataWriter getSweCommonWriter(IDataStreamInfo dsInfo, OutputStream os) throws IOException {
//        // Create COT XML writer (extends XmlDataWriter/AbstractDataWriter)
//        // This will automatically convert SWE data structures to COT format
        CotDataWriter cotWriter = new CotDataWriter();
//
        cotWriter.setDataEncoding(new XMLEncodingImpl());
        cotWriter.setOutput(os);
        cotWriter.setDataComponents(dsInfo.getRecordStructure());
//
//        // Filter out components that are already included in O&M
        cotWriter.setDataComponentFilter(OM_COMPONENTS_FILTER);
//
        return cotWriter;
    }

    protected CotDataReader getSweCommonParser(IDataStreamInfo dsInfo, InputStream is) throws IOException {
        // Create COT XML parser (extends XmlDataParser/AbstractDataParser)
        // This will automatically parse COT format XML into SWE data structures
        CotDataReader cotParser = new CotDataReader();
        cotParser.setDataEncoding(new XMLEncodingImpl());
        cotParser.setDataComponents(dsInfo.getRecordStructure());

        // filter out components that are already included in O&M
        cotParser.setDataComponentFilter(OM_COMPONENTS_FILTER);
        cotParser.setInput(is);
        return cotParser;
    }


    @Override
    public void startCollection() throws IOException, XMLStreamException {
        // Call parent implementation which handles COT writer initialization
        super.startCollection();
    }


    @Override
    public void endCollection(Collection<ResourceLink> links) throws IOException, XMLStreamException {
        // Call parent implementation which handles COT writer cleanup
        super.endCollection(links);
    }
}
