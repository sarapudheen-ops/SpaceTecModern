package com.alibaba.android.arouter.routes;

import com.Autel.maxi.diagnose.ActTestGroupActivity;
import com.Autel.maxi.diagnose.ListLimitedColEditActivity;
import com.Autel.maxi.diagnose.PictureOperateActivity;
import com.Autel.maxi.diagnose.WebPageActivity;
import com.Autel.maxi.diagnose.viewmode.ActTestGroupViewModel;
import com.Autel.maxi.diagnose.viewmode.ListLimitedColEditViewModel;
import com.Autel.maxi.diagnose.viewmode.PictureOperateViewModel;
import com.Autel.maxi.diagnose.viewmode.WebPageViewModel;
import com.alibaba.android.arouter.facade.enums.RouteType;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.facade.template.IRouteGroup;
import java.util.Map;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class ARouter$$Group$$basediagwidget implements IRouteGroup {
    @Override // com.alibaba.android.arouter.facade.template.IRouteGroup
    public void loadInto(Map<String, RouteMeta> atlas) {
        atlas.put("/basediagwidget/diagnose/ActTestGroupActivity", RouteMeta.build(RouteType.ACTIVITY, ActTestGroupActivity.class, "/basediagwidget/diagnose/acttestgroupactivity", "basediagwidget", null, -1, Integer.MIN_VALUE));
        atlas.put("/basediagwidget/diagnose/ListLimitedColEditActivity", RouteMeta.build(RouteType.ACTIVITY, ListLimitedColEditActivity.class, "/basediagwidget/diagnose/listlimitedcoleditactivity", "basediagwidget", null, -1, Integer.MIN_VALUE));
        atlas.put("/basediagwidget/diagnose/PictureOperateActivity", RouteMeta.build(RouteType.ACTIVITY, PictureOperateActivity.class, "/basediagwidget/diagnose/pictureoperateactivity", "basediagwidget", null, -1, Integer.MIN_VALUE));
        atlas.put("/basediagwidget/diagnose/WebPageActivity", RouteMeta.build(RouteType.ACTIVITY, WebPageActivity.class, "/basediagwidget/diagnose/webpageactivity", "basediagwidget", null, -1, Integer.MIN_VALUE));
        atlas.put("/basediagwidget/diagnose/viewmode/ActTestGroupViewModel", RouteMeta.build(RouteType.PROVIDER, ActTestGroupViewModel.class, "/basediagwidget/diagnose/viewmode/acttestgroupviewmodel", "basediagwidget", null, -1, Integer.MIN_VALUE));
        atlas.put("/basediagwidget/diagnose/viewmode/ListLimitedColEditViewModel", RouteMeta.build(RouteType.PROVIDER, ListLimitedColEditViewModel.class, "/basediagwidget/diagnose/viewmode/listlimitedcoleditviewmodel", "basediagwidget", null, -1, Integer.MIN_VALUE));
        atlas.put("/basediagwidget/diagnose/viewmode/PictureOperateViewModel", RouteMeta.build(RouteType.PROVIDER, PictureOperateViewModel.class, "/basediagwidget/diagnose/viewmode/pictureoperateviewmodel", "basediagwidget", null, -1, Integer.MIN_VALUE));
        atlas.put("/basediagwidget/diagnose/viewmode/WebPageViewModel", RouteMeta.build(RouteType.PROVIDER, WebPageViewModel.class, "/basediagwidget/diagnose/viewmode/webpageviewmodel", "basediagwidget", null, -1, Integer.MIN_VALUE));
    }
}
