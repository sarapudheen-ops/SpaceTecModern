package com.alibaba.android.arouter.routes;

import com.Autel.maxi.diagnose.HudImageAdjustActivity;
import com.Autel.maxi.diagnose.HudPositionAdjustActivity;
import com.Autel.maxi.diagnose.ODMTroubleCodeActivity;
import com.alibaba.android.arouter.facade.enums.RouteType;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.facade.template.IRouteGroup;
import java.util.Map;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class ARouter$$Group$$diagnose implements IRouteGroup {
    @Override // com.alibaba.android.arouter.facade.template.IRouteGroup
    public void loadInto(Map<String, RouteMeta> atlas) {
        atlas.put("/diagnose/HudImageAdjustActivity", RouteMeta.build(RouteType.ACTIVITY, HudImageAdjustActivity.class, "/diagnose/hudimageadjustactivity", "diagnose", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagnose/HudPositionAdjustActivity", RouteMeta.build(RouteType.ACTIVITY, HudPositionAdjustActivity.class, "/diagnose/hudpositionadjustactivity", "diagnose", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagnose/TroubleCodeActivity", RouteMeta.build(RouteType.ACTIVITY, ODMTroubleCodeActivity.class, "/diagnose/troublecodeactivity", "diagnose", null, -1, Integer.MIN_VALUE));
    }
}
