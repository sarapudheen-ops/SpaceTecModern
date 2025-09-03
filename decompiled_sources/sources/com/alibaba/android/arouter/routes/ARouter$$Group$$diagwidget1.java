package com.alibaba.android.arouter.routes;

import com.Autel.maxi.diagnose.viewmode.ConfirmationViewModel;
import com.Autel.maxi.diagnose.viewmode.KeyChipDataViewModel;
import com.alibaba.android.arouter.facade.enums.RouteType;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.facade.template.IRouteGroup;
import java.util.Map;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class ARouter$$Group$$diagwidget1 implements IRouteGroup {
    @Override // com.alibaba.android.arouter.facade.template.IRouteGroup
    public void loadInto(Map<String, RouteMeta> atlas) {
        atlas.put("/diagwidget1/diagnose/viewmode/ConfirmationViewModel", RouteMeta.build(RouteType.PROVIDER, ConfirmationViewModel.class, "/diagwidget1/diagnose/viewmode/confirmationviewmodel", "diagwidget1", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidget1/diagnose/viewmode/KeyChipDataViewModel", RouteMeta.build(RouteType.PROVIDER, KeyChipDataViewModel.class, "/diagwidget1/diagnose/viewmode/keychipdataviewmodel", "diagwidget1", null, -1, Integer.MIN_VALUE));
    }
}
