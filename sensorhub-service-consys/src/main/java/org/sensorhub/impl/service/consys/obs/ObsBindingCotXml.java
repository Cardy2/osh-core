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

import com.ctc.wstx.api.WstxOutputProperties;
import com.google.common.collect.Sets;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import net.opengis.swe.v20.DataComponent;
import net.opengis.swe.v20.DataType;
import org.sensorhub.api.common.BigId;
import org.sensorhub.api.common.IdEncoders;
import org.sensorhub.api.data.*;
import org.sensorhub.api.datastore.feature.IFoiStore;
import org.sensorhub.api.datastore.obs.DataStreamKey;
import org.sensorhub.api.datastore.obs.IObsStore;
import org.sensorhub.impl.service.consys.ResourceParseException;
import org.sensorhub.impl.service.consys.SWECommonUtils;
import org.sensorhub.impl.service.consys.ServiceErrors;
import org.sensorhub.impl.service.consys.obs.ObsHandler.ObsHandlerContextData;
import org.sensorhub.impl.service.consys.resource.*;
import org.sensorhub.utils.SWEDataUtils;
import org.vast.cdm.common.DataStreamWriter;
import org.vast.data.AbstractDataBlock;
import org.vast.data.DataBlockMixed;
import org.vast.data.DataRecordImpl;
import org.vast.data.XMLEncodingImpl;
import org.vast.swe.BinaryDataWriter;
import org.vast.swe.SWEConstants;
import org.vast.swe.SWEHelper;
import org.vast.swe.ScalarIndexer;
import org.vast.swe.fast.*;
import org.vast.swe.helper.GeoPosHelper;
import net.opengis.swe.v20.DataBlock;
import org.vast.util.DateTimeFormat;
import org.vast.util.ReaderException;
import org.vast.xml.DOMHelper;
import net.opengis.swe.v20.DataRecord;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.stream.XMLStreamWriter;
import org.vast.swe.helper.CoTHelper;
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
    IFoiStore foiStore;
    protected DataRecord dataRec;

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

            // init result writer only in case of single datastream
            // otherwise we'll do it later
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

        CoTHelper fac = new CoTHelper();

        String vers = "2.0";

        dataRec = (DataRecord) fac.createRecord()
                .label("<event>")
                .addField("version", fac.createCoTVersion())
                .addField("type", fac.createType())
                .addField("uid", fac.createUID())
                .addField("time", fac.createPrecisionTimeStamp())
                .addField("start-time", fac.createStartTime())
                .addField("stale-time", fac.createStaleTime())
                .addField("how", fac.createHow())
                .label("</event>")
                .label("<point>")
                .addField("lat", fac.createLatitude())
                .addField("lon", fac.createLongitude())
                .addField("ce", fac.createCE())
                // hae here?.....
                .addField("le", fac.createLE())
                .label("</point>")
                .label("<detail>")
                // <track course="0" speed="0"/>
                .label("<remarks>")
                .addField("source", fac.createRmkSrc())
                .addField("time", fac.createPrecisionTimeStamp())
                .label("</remarks>")
                .label("</detail>");

        try {
            // Configure the reader with the COT data structure
            xmlReader.setDataComponents(dataRec);
            xmlReader.setDataComponentFilter(OM_COMPONENTS_FILTER);
            
            // Parse the COT XML structure into a DataBlock
            var dataBlock = xmlReader.parseNextBlock();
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

        return newObs;
    }

    @Override
    public void serialize(BigId key, IObsData obs, boolean showLinks, CotDataWriter cotWriter) throws IOException, XMLStreamException {

        var dataStream = this.obsStore.getDataStreams().get(new DataStreamKey(obs.getDataStreamID()));
        var obsId = idEncoders.getObsIdEncoder().encodeID(key);
        var obsName = dataStream.getOutputName();
        var observation = dataStream.getOutputName();


        var recordStruct = ((DataRecordImpl) dataStream.getRecordStructure()).getFieldList();
        var resultBlock = ((DataBlockMixed) obs.getResult()).getUnderlyingObject();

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
        // Start COT document
        cotWriter.startStream(false); // Don't add wrapper
        // Write COT event element with attributes
        cotWriter.writeCotStartElement("event");

        int ii = 0;

        for (AbstractDataBlock abstractResultBlock : resultBlock) {
            String value = abstractResultBlock.getStringValue();
            String fieldName = recordStruct.get(ii).getName();
            OffsetDateTime timeResult = null;

            switch (fieldName) {
//                case "time":
//                    timeResult = resultBlock[ii].getDateTime();
//                    cotWriter.writeCotAttribute("time", timeResult.toString());
//                    break;
                case "version":
                    cotWriter.writeCotAttribute("version", value);
                    break;
                case "uid":
                    cotWriter.writeCotAttribute("uid", value);
                    break;
                case "type":
                    cotWriter.writeCotAttribute("type", value);
                    break;
                case "description":
                    cotWriter.writeCotAttribute("description", value);
                    break;
                case "atom":
                    cotWriter.writeCotAttribute("atom", value);
                    break;
                case "root-type":
                    cotWriter.writeCotAttribute("root-type", value);
                    break;
                case "affiliation":
                    cotWriter.writeCotAttribute("affiliation", value);
                    break;
                case "domain":
                    cotWriter.writeCotAttribute("domain", value);
                    break;
                case "icon-ref":
                    cotWriter.writeCotAttribute("icon-ref", value);
                    break;
                case "time-detected":
                    timeResult = resultBlock[ii].getDateTime();
                    cotWriter.writeCotAttribute("time-detected", timeResult.toString());
                    break;
                case "stale-time":
                    timeResult = resultBlock[ii].getDateTime();
                    cotWriter.writeCotAttribute("stale-time", timeResult.toString());
                    break;
                case "how":
                    cotWriter.writeCotAttribute("how", value);
                    break;
                default:
                    // Handle other fields or skip
                    break;
            }
            ii++;
        }




        // Extract location data and write point element
        Set<Integer> locationComponents = new HashSet<>();
        for (int i = 0; i < dataStream.getRecordStructure().getComponentCount(); i++) {
            var component = dataStream.getRecordStructure().getComponent(i);
            if (LOCATION_DEFINITIONS.contains(component.getDefinition())) {
                locationComponents.add(i);
            }
        }

        double longitude = 0.0;
        double latitude = 0.0;
        double hae = 9999999.0;
        double ce = 9999999.0;
        double le = 9999999.0;

        for (int index : locationComponents) {
            var locationDataBlock = ((DataBlockMixed) obs.getResult()).getUnderlyingObject()[index];
            if (locationDataBlock != null && locationDataBlock.getAtomCount() >= 2) {
                latitude = locationDataBlock.getDoubleValue(0);
                longitude = locationDataBlock.getDoubleValue(1);
                if (locationDataBlock.getAtomCount() >= 3) {
                    hae = locationDataBlock.getDoubleValue(2);
                }
            }
        }

        // Write point element
        cotWriter.writeCotStartElement("point");
        cotWriter.writeCotAttribute("lat", String.valueOf(latitude));
        cotWriter.writeCotAttribute("lon", String.valueOf(longitude));
        cotWriter.writeCotAttribute("hae", String.valueOf(hae));
        cotWriter.writeCotAttribute("ce", String.valueOf(ce));
        cotWriter.writeCotAttribute("le", String.valueOf(le));
        cotWriter.writeCotEndElement(); // point

        // Write detail element
        cotWriter.writeCotStartElement("detail");
        
        // Write remarks with source information
        cotWriter.writeCotStartElement("remarks");
        cotWriter.writeCotCharacters("Source: " + (obsName != null ? obsName : "OpenSensorHub"));
        cotWriter.writeCotEndElement(); // remarks

        // Write result data using cotWriter - it extends XmlDataWriter so it can write SWE data as XML
        // Get or create result writer for this datastream and configure it
        var resultWriter = resultWriters.computeIfAbsent(obs.getDataStreamID(),
            k -> {
                try {
                    // Create a new CotDataWriter configured for this datastream
                    CotDataWriter writer = new CotDataWriter();
                    writer.setDataComponents(dataStream.getRecordStructure());
                    writer.setDataComponentFilter(OM_COMPONENTS_FILTER);
                    writer.setDataEncoding(new XMLEncodingImpl());
                    // Share the same XMLStreamWriter so it writes to the same output stream
                    // This is a bit of a hack - we access the protected xmlWriter field
                    // A better approach would be to add a method to set the XMLStreamWriter
                    return writer;
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        
        // Write result data - CotDataWriter extends XmlDataWriter so it can write SWE data
        // The result data will be written as child XML elements inside detail
        if (resultWriter instanceof CotDataWriter resultCotWriter) {
            // Configure the writer to use the same XMLStreamWriter as cotWriter
            // Since both extend XmlDataWriter, they both have the xmlWriter field
            // We'll use cotWriter directly since it's already set up
            cotWriter.setDataComponents(dataStream.getRecordStructure());
            cotWriter.setDataComponentFilter(OM_COMPONENTS_FILTER);
            cotWriter.write(obs.getResult());
        }

        cotWriter.writeCotEndElement(); // detail
        cotWriter.writeCotEndElement(); // event
        
        cotWriter.flush();

    }

    protected CotDataWriter getCotWriter(OutputStream os, PropertyFilter propFilter) throws IOException {
        // Note: setSerializeNulls() is JSON-specific and not applicable to XML/COT format
        // XML elements either exist or they don't - there's no concept of null serialization
        return super.getCotWriter(os, propFilter);
    }

    protected AbstractDataWriter getSweCommonWriter(BigId dsID, OutputStream os) throws IOException {
        var dsInfo = obsStore.getDataStreams().get(new DataStreamKey(dsID));

        return getSweCommonWriter(dsInfo, os);
    }

    protected AbstractDataWriter getSweCommonWriter(IDataStreamInfo dsInfo, OutputStream os) throws IOException {
        // Create COT XML writer (extends XmlDataWriter/AbstractDataWriter)
        // This will automatically convert SWE data structures to COT format
        CotDataWriter cotWriter = new CotDataWriter();
        cotWriter.setDataEncoding(new XMLEncodingImpl());
        cotWriter.setOutput(os);
        cotWriter.setDataComponents(dsInfo.getRecordStructure());
        
        // Filter out components that are already included in O&M
        cotWriter.setDataComponentFilter(OM_COMPONENTS_FILTER);
        
        return cotWriter;
    }

    protected CotDataReader getSweCommonParser(IDataStreamInfo dsInfo, InputStream is) throws IOException {
        // Create COT XML parser (extends XmlDataParser/AbstractDataParser)
        // This will automatically parse COT format XML into SWE data structures
        CotDataReader cotParser = new CotDataReader();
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
