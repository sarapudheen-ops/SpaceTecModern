package com.alibaba.android.arouter.facade.service;

import android.content.Context;
import com.alibaba.android.arouter.facade.Postcard;
import com.alibaba.android.arouter.facade.template.IProvider;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public interface DegradeService extends IProvider {
    void onLost(Context context, Postcard postcard);
}
