package com.example.extend;

import de.splatgames.aether.weaver.api.model.PointSpec;
import de.splatgames.aether.weaver.api.spi.CodeView;
import de.splatgames.aether.weaver.api.spi.InjectionPoint;
import de.splatgames.aether.weaver.api.spi.MethodView;
import de.splatgames.aether.weaver.api.spi.Reporter;
import de.splatgames.aether.weaver.api.spi.Site;

import java.lang.classfile.CodeElement;
import java.lang.classfile.instruction.ReturnInstruction;
import java.util.List;

// @start region="extend-point"
public final class LastReturnPoint implements InjectionPoint {

    public static final String ID = "shop:LAST_RETURN";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public TargetRequirement targetRequirement() {
        return TargetRequirement.FORBIDDEN;
    }

    @Override
    public List<Site> find(MethodView method, CodeView code,
                           PointSpec spec, Reporter reporter) {
        List<CodeElement> elements = code.elements();
        for (int i = elements.size() - 1; i >= 0; i--) {
            if (elements.get(i) instanceof ReturnInstruction ret) {
                return List.of(new Site(i, Site.Kind.METHOD_EXIT, ret));
            }
        }
        return List.of();
    }
}
// @end
