package org.sensorhub.ui;

import net.opengis.sensorml.v20.*;
import net.opengis.*;
import net.opengis.swe.v20.AbstractSWEIdentifiable;
import net.opengis.swe.v20.DataComponent;

import java.util.*;

public class SMLSanitizer {

    public static void sanitizeProcess(AbstractProcess process) {
        if (process instanceof AggregateProcess agg) {

            sanitizeIOList(agg.getInputList(), "input");
            sanitizeIOList(agg.getOutputList(), "output");
            sanitizeIOList(agg.getParameterList(), "param");
            sanitizeComponentList(agg.getComponentList());

            // recurse into child components
            for (AbstractProcess comp : agg.getComponentList()) {
                if (comp.getInputList() instanceof AbstractProcess child) {
                    sanitizeProcess(child);
                }
            }
        }
        else if (process instanceof SimpleProcess simp) {
            sanitizeIOList(simp.getInputList(), "input");
            sanitizeIOList(simp.getOutputList(), "output");
            sanitizeIOList(simp.getParameterList(), "param");
        }
    }

    private static void sanitizeIOList(OgcPropertyList<AbstractSWEIdentifiable> list, String baseName) {
        if (list == null) return;
        Set<String> seen = new HashSet<>();
        List<OgcProperty<AbstractSWEIdentifiable>> prop = list.getProperties();

        for (int i = 0; i < prop.size(); i++) {
            OgcProperty<AbstractSWEIdentifiable> ogcProp = prop.get(i);
                String name = ogcProp.getName();
                if (name == null || name.isBlank()) {
                    name = baseName + "_" + i;
                    ogcProp.setName(name);
                }
                if (!seen.add(name)) {
                    // duplicate → rename with suffix
                    String newName = makeUnique(name, seen);
                    ogcProp.setName(newName);
                    seen.add(newName);
                }
            }

    }

    private static void sanitizeComponentList(OgcPropertyList<AbstractProcess> list) {
        if (list == null) return;
        List<OgcProperty<AbstractProcess>> prop = list.getProperties();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < prop.size(); i++) {
            OgcProperty<AbstractProcess> ogcProp = prop.get(i);
            String name = ogcProp.getName();
            if (name == null || name.isBlank()) {
                name = "component_" + i;
                ogcProp.setName(name);
            }
            if (!seen.add(name)) {
                String newName = makeUnique(name, seen);
                ogcProp.setName(newName);
                seen.add(newName);
            }
        }
    }

    private static String makeUnique(String base, Set<String> seen) {
        int counter = 1;
        String newName;
        do {
            newName = base + "_" + counter++;
        } while (seen.contains(newName));
        return newName;
    }
}
