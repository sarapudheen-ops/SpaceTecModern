package com.alibaba.android.arouter.routes;

import com.Autel.buniesslib.activity.TestActivity;
import com.Autel.buniesslib.activity.weblink.QuickWebLinkActivity;
import com.alibaba.android.arouter.facade.enums.RouteType;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.facade.template.IRouteGroup;
import java.util.Map;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class ARouter$$Group$$businessLib implements IRouteGroup {
    @Override // com.alibaba.android.arouter.facade.template.IRouteGroup
    public void loadInto(Map<String, RouteMeta> atlas) {
        atlas.put("/businessLib/autel/activity/buniesslib/QuickWebLinkActivity", RouteMeta.build(RouteType.ACTIVITY, QuickWebLinkActivity.class, "/businesslib/autel/activity/buniesslib/quickweblinkactivity", "businesslib", null, -1, Integer.MIN_VALUE));
        atlas.put("/businessLib/autel/activity/buniesslib/TestActivity", RouteMeta.build(RouteType.ACTIVITY, TestActivity.class, "/businesslib/autel/activity/buniesslib/testactivity", "businesslib", null, -1, Integer.MIN_VALUE));
    }
}
