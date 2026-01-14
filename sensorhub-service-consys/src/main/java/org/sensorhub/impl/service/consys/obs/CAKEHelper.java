/***************************** BEGIN LICENSE BLOCK ***************************

 Copyright (C) 2021 Botts Innovative Research, Inc. All Rights Reserved.

 ******************************* END LICENSE BLOCK ***************************/
package org.sensorhub.impl.service.consys.obs;

import net.opengis.swe.v20.Category;
import net.opengis.swe.v20.Quantity;
import net.opengis.swe.v20.Text;
import net.opengis.swe.v20.Time;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vast.swe.SWEHelper;
import org.vast.swe.helper.GeoPosHelper;

/* TODO
    Clean up labels as more information is gathered
    Add extra helpers if needed
 */

public class CAKEHelper extends GeoPosHelper {

    private static final Logger logger = LoggerFactory.getLogger(CAKEHelper.class);

    //*** Event Helpers

    public Time createPrecisionTimeStamp(){
        return createTime()
                .asSamplingTimeIsoUTC()
                .name("time")
                .description("time stamp: when the event was generated")
                .build();
    }
    public Quantity createCoTVersion(){
        return createQuantity()
                .name("version")
                .label("Version")
                .definition(SWEHelper.getPropertyUri("cot-version"))
                .description("Schema version of this event instance (e.g. 2.0)")
                .build();
    }
    public Category createUID(){
        return createCategory()
                .name("uid")
                .label("UID")
                .definition(SWEHelper.getPropertyUri("id"))
                .description("Globally unique name for this information on this event")
                .build();
    }

    public Category createType(){
        return createCategory()
                .name("type")
                .label("Type")
                .definition(SWEHelper.getPropertyUri("cot-type"))
                .description("Hierarchically organized hint about event type")
                .build();
    }
    public Text createDescription(){
        return createText()
                .name("description")
                .label("Description")
                .definition(SWEHelper.getPropertyUri("cot-type-description"))
                .description("Human-readable description of CoT type.")
                .build();
    }
    public Category createRootType(){
        return createCategory()
                .name("root-type")
                .label("Root Type")
                .definition(SWEHelper.getPropertyUri("cot-type-root"))
                .description("Designates what type of event is represented")
                .addAllowedValues("Atom", "Bit", "Tasking", "Reply")
                .build();
    }
    public Category createAffiliation(){
        return createCategory()
                .name("affiliation")
                .label("Affiliation")
                .definition(SWEHelper.getPropertyUri("cot-type-affiliation"))
                .description("affiliation of target ('p' pending, 'u' unknown,'a' assumed friend,'f' friend,'n' neutral,'s' suspect,'h' hostile,'j' joker,'k' faker,'o' none specified,'x' other)")
                .addAllowedValues("pending", "unknown", "assumed friend", "friend", "neutral", "suspect", "hostile", "joker", "faker", "none specified", "other", "N/A")
                .build();
    }
    public Category createDomain(){
        return createCategory()
                .name("domain")
                .label("Domain")
                .definition(SWEHelper.getPropertyUri("cot-type-domain"))
                .description("Battle dimension ('P' Space, 'A' Air,'G' Ground,'S' Sea Surface,'U' Sea Subsurface, 'F' SOF, 'X' Other,'Z' Unknown").addAllowedValues("Space", "Air", "Ground", "Sea Surface", "Sea Subsurface", "SOF", "Other", "Unknown").build();
    }
    public Text createIconRef(){
        return createText()
                .name("icon-ref")
                .label("Icon Reference")
                .definition(SWEHelper.getPropertyUri("icon-reference"))
                .description("String used to reference icon for point marker.")
                .build();
    }
    public Time createStartTime(){
        return createTime()
                .asSamplingTimeIsoUTC()
                .name("start-time")
                .label("Start Time")
                .definition(SWEHelper.getPropertyUri("start-time"))
                .description("starting time when an event should be considered valid")
                .build();
    }
    public Time createStaleTime(){
        return createTime()
                .asSamplingTimeIsoUTC()
                .name("stale-time")
                .label("Stale Time")
                .definition(SWEHelper.getPropertyUri("stale-time"))
                .description("ending time when an event should no longer be considered valid")
                .build();
    }
    public Text createHow(){
        return createText()
                .name("how")
                .label("How")
                .definition(SWEHelper.getPropertyUri("cot-how"))
                .description("Gives a hint about how the coordinates were generated")
                .build();
    }
    public Text createHowDescription(){
        return createText()
                .name("how-description")
                .label("How Description")
                .definition(SWEHelper.getPropertyUri("cot-how-description"))
                .description("Human-readable description of Cot How")
                .build();
    }
    public Quantity createCE(){
        return createQuantity()
                .name("ce")
                .label("Circular Error")
                .definition(SWEHelper.getPropertyUri("cot-ce"))
                .description("Circular 1-sigma or a circular area about the point in meters")
                .uomCode("m")
                .build();
    }
    public Quantity createLE(){
        return createQuantity()
                .name("le")
                .label("Linear Error")
                .definition(SWEHelper.getPropertyUri("cot-le"))
                .description("Linear 1-sigma error or an altitude range about the point in meters")
                .uomCode("m")
                .build();
    }
    public Text createDetailString(){
        return createText()
                .name("detail-string")
                .label("Detail String")
                .definition(SWEHelper.getPropertyUri("cot-detail"))
                .description("Detail message as a string")
                .build();

    }

    // Details

    //Remarks

    public Text createRemarks(){
        return createText()
                .name("remarks")
                .label("Remarks")
                .definition(SWEHelper.getPropertyUri("cake-remarks"))
                .description("Additional remarks added to pointmarker")
                .build();
    }

    public Text createRemarksSourceID(){
        return createText()
                .name("remarks-source-id")
                .label("Source ID")
                .definition(SWEHelper.getPropertyUri("cake-remarkssourceid"))
                .description("ID of Source related to remarks")
                .build();
    }

    public Text createRemarksTo(){
        return createText()
                .name("remarks-to")
                .label("Remarks - To")
                .definition(SWEHelper.getPropertyUri("cake-remarksto"))
                .description("Remarks - To")
                .build();
    }

    // Contact

    public Text createContactCallsign (){
        return createText()
                .name("callsign")
                .label("Contact - Callsign")
                .definition(SWEHelper.getPropertyUri("cake-callsign"))
                .description("Contact - Callsign")
                .build();
    }

    // Track

    public Quantity createTrackCourse(){
        return createQuantity()
                .name("track-course")
                .label("Course")
                .definition(SWEHelper.getPropertyUri("cake-course"))
                .description("Track Course")
                .build();
    }

        public Quantity createTrackSpeed(){
            return createQuantity()
                    .name("track-speed")
                    .label("Speed (knots)")
                    .definition(SWEHelper.getPropertyUri("cake-speed"))
                    .description("Track Speed")
                    .build();
        }


    // Remark Details

    public Text createUUID(){
    return createText()
            .name("uuid")
            .label("UUID")
            .definition(SWEHelper.getPropertyUri("cake-uuid"))
            .build();
    }

    public Text createName(){
        return createText()
                .name("name")
                .label("Name")
                .definition(SWEHelper.getPropertyUri("cake-name"))
                .build();
    }
    public Text createSerialID(){
        return createText()
                .name("serial-id")
                .label("Serial ID")
                .definition(SWEHelper.getPropertyUri("cake-serial-id"))
                .build();
    }

    public Text createRadarSerialID(){
        return createText()
                .name("radar-serial-id")
                .label("Radar Serial ID")
                .definition(SWEHelper.getPropertyUri("cake-radar-serial-id"))
                .build();
    }
    public Text createSize(){
        return createText()
                .name("size")
                .label("Size (sq meters)")
                .definition(SWEHelper.getPropertyUri("cake-size"))
                .build();
    }
    public Text createRemarksTrackQuality(){
        return createText()
                .name("track-quality")
                .label("Track Quality")
                .definition(SWEHelper.getPropertyUri("cake-track-quality"))
                .description("Track Quality")
                .build();
    }

    public Time createTimeDetected(){
        return createTime()
                .asSamplingTimeIsoUTC()
                .name("time-detected")
                .label("Time Detected")
                .definition(SWEHelper.getPropertyUri("time-detected"))
                .description("time first detected")
                .build();
    }
    public Time createTimeFound(){
        return createTime()
                .asSamplingTimeIsoUTC()
                .name("time-found")
                .label("Time Found")
                .definition(SWEHelper.getPropertyUri("time-found"))
                .description("time found")
                .build();
    }
}
