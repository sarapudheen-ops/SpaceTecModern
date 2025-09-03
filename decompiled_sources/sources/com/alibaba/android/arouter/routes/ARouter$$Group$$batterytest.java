package com.alibaba.android.arouter.routes;

import com.Autel.maxi.diagnose.battery.batterList.BatteryListActivity;
import com.Autel.maxi.diagnose.battery.battertresult.BatteryResultAcitivty;
import com.Autel.maxi.diagnose.battery.batterydata.BatteryDataActivity;
import com.Autel.maxi.diagnose.battery.batterylithium.BatteryLithiumActivity;
import com.Autel.maxi.diagnose.battery.batterymessagebox.BatteryMessageBoxActivity;
import com.Autel.maxi.diagnose.battery.batteryprogress.BatteryProgressActivity;
import com.Autel.maxi.diagnose.battery.batteryreset.BatteryResetActivity;
import com.Autel.maxi.diagnose.battery.cartest.CarTestActivity;
import com.Autel.maxi.diagnose.battery.confirmation.ConfirmationActivity;
import com.Autel.maxi.diagnose.battery.input.InputActivity;
import com.Autel.maxi.diagnose.battery.menu.MenuActivity;
import com.Autel.maxi.diagnose.battery.picture.BatteryPictureActivity;
import com.Autel.maxi.diagnose.battery.report.PrintReportActivity;
import com.Autel.maxi.diagnose.battery.smallmessagebox.BatterySmallMessageBoxActivity;
import com.alibaba.android.arouter.facade.enums.RouteType;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.facade.template.IRouteGroup;
import java.util.Map;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class ARouter$$Group$$batterytest implements IRouteGroup {
    @Override // com.alibaba.android.arouter.facade.template.IRouteGroup
    public void loadInto(Map<String, RouteMeta> atlas) {
        atlas.put("/batterytest/diagnose/battery/batterList/BatteryListActivity", RouteMeta.build(RouteType.ACTIVITY, BatteryListActivity.class, "/batterytest/diagnose/battery/batterlist/batterylistactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/battertresult/BatteryResultAcitivty", RouteMeta.build(RouteType.ACTIVITY, BatteryResultAcitivty.class, "/batterytest/diagnose/battery/battertresult/batteryresultacitivty", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/batterydata/BatteryDataActivity", RouteMeta.build(RouteType.ACTIVITY, BatteryDataActivity.class, "/batterytest/diagnose/battery/batterydata/batterydataactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/batterylithium/BatteryLithiumActivity", RouteMeta.build(RouteType.ACTIVITY, BatteryLithiumActivity.class, "/batterytest/diagnose/battery/batterylithium/batterylithiumactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/batterymessagebox/BatteryMessageBoxActivity", RouteMeta.build(RouteType.ACTIVITY, BatteryMessageBoxActivity.class, "/batterytest/diagnose/battery/batterymessagebox/batterymessageboxactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/batteryprogress/BatteryProgressActivity", RouteMeta.build(RouteType.ACTIVITY, BatteryProgressActivity.class, "/batterytest/diagnose/battery/batteryprogress/batteryprogressactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/batteryreset/BatteryResetActivity", RouteMeta.build(RouteType.ACTIVITY, BatteryResetActivity.class, "/batterytest/diagnose/battery/batteryreset/batteryresetactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/cartest/CarTestActivity", RouteMeta.build(RouteType.ACTIVITY, CarTestActivity.class, "/batterytest/diagnose/battery/cartest/cartestactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/confirmation/ConfirmationActivity", RouteMeta.build(RouteType.ACTIVITY, ConfirmationActivity.class, "/batterytest/diagnose/battery/confirmation/confirmationactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/input/InputActivity", RouteMeta.build(RouteType.ACTIVITY, InputActivity.class, "/batterytest/diagnose/battery/input/inputactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/menu/MenuActivity", RouteMeta.build(RouteType.ACTIVITY, MenuActivity.class, "/batterytest/diagnose/battery/menu/menuactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/picture/BatteryPictureActivity", RouteMeta.build(RouteType.ACTIVITY, BatteryPictureActivity.class, "/batterytest/diagnose/battery/picture/batterypictureactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/report/PrintReportActivity", RouteMeta.build(RouteType.ACTIVITY, PrintReportActivity.class, "/batterytest/diagnose/battery/report/printreportactivity", "batterytest", null, -1, Integer.MIN_VALUE));
        atlas.put("/batterytest/diagnose/battery/smallmessagebox/BatterySmallMessageBoxActivity", RouteMeta.build(RouteType.ACTIVITY, BatterySmallMessageBoxActivity.class, "/batterytest/diagnose/battery/smallmessagebox/batterysmallmessageboxactivity", "batterytest", null, -1, Integer.MIN_VALUE));
    }
}
