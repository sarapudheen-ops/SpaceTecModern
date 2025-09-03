package com.alibaba.android.arouter.routes;

import com.Autel.maxi.diagnose.ConfirmationActivity;
import com.Autel.maxi.diagnose.FreezeFrameListActivity;
import com.Autel.maxi.diagnose.KeyChipDataActivity;
import com.Autel.maxi.diagnose.TestActivity;
import com.Autel.maxi.diagnose.WheelAlignCameraReplaceActivity;
import com.Autel.maxi.diagnose.WheelAlignCameraReplaceTipsActivity;
import com.Autel.maxi.diagnose.WheelAlignCarHeightAdjustLNActivity;
import com.Autel.maxi.diagnose.WheelAlignMeaPrepHeightInputActivity;
import com.Autel.maxi.diagnose.viewmode.MulFreezeFrameListViewModel;
import com.Autel.maxi.diagnose.viewmode.TestViewModel;
import com.alibaba.android.arouter.facade.enums.RouteType;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.facade.template.IRouteGroup;
import java.util.Map;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class ARouter$$Group$$diagwidgetbase implements IRouteGroup {
    @Override // com.alibaba.android.arouter.facade.template.IRouteGroup
    public void loadInto(Map<String, RouteMeta> atlas) {
        atlas.put("/diagwidgetbase/diagnose/ConfirmationActivity", RouteMeta.build(RouteType.ACTIVITY, ConfirmationActivity.class, "/diagwidgetbase/diagnose/confirmationactivity", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/FreezeFrameListActivity", RouteMeta.build(RouteType.ACTIVITY, FreezeFrameListActivity.class, "/diagwidgetbase/diagnose/freezeframelistactivity", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/KeyChipDataActivity", RouteMeta.build(RouteType.ACTIVITY, KeyChipDataActivity.class, "/diagwidgetbase/diagnose/keychipdataactivity", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/TestActivity", RouteMeta.build(RouteType.ACTIVITY, TestActivity.class, "/diagwidgetbase/diagnose/testactivity", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/TestViewModel", RouteMeta.build(RouteType.PROVIDER, TestViewModel.class, "/diagwidgetbase/diagnose/testviewmodel", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/WheelAlignCameraReplaceActivity", RouteMeta.build(RouteType.ACTIVITY, WheelAlignCameraReplaceActivity.class, "/diagwidgetbase/diagnose/wheelaligncamerareplaceactivity", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/WheelAlignCameraReplaceTipsActivity", RouteMeta.build(RouteType.ACTIVITY, WheelAlignCameraReplaceTipsActivity.class, "/diagwidgetbase/diagnose/wheelaligncamerareplacetipsactivity", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/WheelAlignCarHeightAdjustLNActivity", RouteMeta.build(RouteType.ACTIVITY, WheelAlignCarHeightAdjustLNActivity.class, "/diagwidgetbase/diagnose/wheelaligncarheightadjustlnactivity", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/WheelAlignMeaPrepHeightInputActivity", RouteMeta.build(RouteType.ACTIVITY, WheelAlignMeaPrepHeightInputActivity.class, "/diagwidgetbase/diagnose/wheelalignmeaprepheightinputactivity", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
        atlas.put("/diagwidgetbase/diagnose/viewmode/FreezeFrameViewModel", RouteMeta.build(RouteType.PROVIDER, MulFreezeFrameListViewModel.class, "/diagwidgetbase/diagnose/viewmode/freezeframeviewmodel", "diagwidgetbase", null, -1, Integer.MIN_VALUE));
    }
}
