package com.alibaba.android.arouter.routes;

import com.alibaba.android.arouter.facade.template.IRouteGroup;
import com.alibaba.android.arouter.facade.template.IRouteRoot;
import java.util.Map;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class ARouter$$Root$$diagwidget implements IRouteRoot {
    @Override // com.alibaba.android.arouter.facade.template.IRouteRoot
    public void loadInto(Map<String, Class<? extends IRouteGroup>> routes) {
        routes.put("basediagwidget", ARouter$$Group$$basediagwidget.class);
        routes.put("diagwidgetbase", ARouter$$Group$$diagwidgetbase.class);
    }
}
