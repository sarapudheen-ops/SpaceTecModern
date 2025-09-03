package com.alibaba.android.arouter.facade.service;

import com.alibaba.android.arouter.facade.template.IProvider;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public interface SerializationService extends IProvider {
    <T> T json2Object(String str, Class<T> cls);

    String object2Json(Object obj);
}
