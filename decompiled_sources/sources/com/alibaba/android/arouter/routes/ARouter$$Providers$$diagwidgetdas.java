package com.alibaba.android.arouter.routes;

import com.Autel.maxi.diagnose.view.HeadSideView;
import com.alibaba.android.arouter.facade.enums.RouteType;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.facade.template.IProviderGroup;
import java.util.Map;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class ARouter$$Providers$$diagwidgetdas implements IProviderGroup {
    @Override // com.alibaba.android.arouter.facade.template.IProviderGroup
    public void loadInto(Map<String, RouteMeta> providers) {
        providers.put("com.Autel.maxi.base.view.IHeaderSideView", RouteMeta.build(RouteType.PROVIDER, HeadSideView.class, "/diagwidget/diagnose/headsideview", "diagwidget", null, -1, Integer.MIN_VALUE));
    }
}
