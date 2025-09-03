package com.alibaba.android.arouter.core;

import android.content.Context;
import android.net.Uri;
import com.alibaba.android.arouter.exception.HandlerException;
import com.alibaba.android.arouter.exception.NoRouteFoundException;
import com.alibaba.android.arouter.facade.Postcard;
import com.alibaba.android.arouter.facade.enums.TypeKind;
import com.alibaba.android.arouter.facade.model.RouteMeta;
import com.alibaba.android.arouter.facade.template.IInterceptorGroup;
import com.alibaba.android.arouter.facade.template.IProvider;
import com.alibaba.android.arouter.facade.template.IProviderGroup;
import com.alibaba.android.arouter.facade.template.IRouteGroup;
import com.alibaba.android.arouter.facade.template.IRouteRoot;
import com.alibaba.android.arouter.launcher.ARouter;
import com.alibaba.android.arouter.utils.ClassUtils;
import com.alibaba.android.arouter.utils.Consts;
import com.alibaba.android.arouter.utils.MapUtils;
import com.alibaba.android.arouter.utils.TextUtils;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public class LogisticsCenter {
    static ThreadPoolExecutor executor;
    private static Context mContext;

    public static synchronized void init(Context context, ThreadPoolExecutor tpe) throws HandlerException {
        mContext = context;
        executor = tpe;
        try {
            List<String> classFileNames = ClassUtils.getFileNameByPackageName(mContext, Consts.ROUTE_ROOT_PAKCAGE);
            for (String className : classFileNames) {
                if (className.startsWith("com.alibaba.android.arouter.routes.ARouter$$Root")) {
                    ((IRouteRoot) Class.forName(className).getConstructor(new Class[0]).newInstance(new Object[0])).loadInto(Warehouse.groupsIndex);
                } else if (className.startsWith("com.alibaba.android.arouter.routes.ARouter$$Interceptors")) {
                    ((IInterceptorGroup) Class.forName(className).getConstructor(new Class[0]).newInstance(new Object[0])).loadInto(Warehouse.interceptorsIndex);
                } else if (className.startsWith("com.alibaba.android.arouter.routes.ARouter$$Providers")) {
                    ((IProviderGroup) Class.forName(className).getConstructor(new Class[0]).newInstance(new Object[0])).loadInto(Warehouse.providersIndex);
                }
            }
            if (Warehouse.groupsIndex.size() == 0) {
                ARouter.logger.error("ARouter::", "No mapping files were found, check your configuration please!");
            }
            if (ARouter.debuggable()) {
                ARouter.logger.debug("ARouter::", String.format(Locale.getDefault(), "LogisticsCenter has already been loaded, GroupIndex[%d], InterceptorIndex[%d], ProviderIndex[%d]", Integer.valueOf(Warehouse.groupsIndex.size()), Integer.valueOf(Warehouse.interceptorsIndex.size()), Integer.valueOf(Warehouse.providersIndex.size())));
            }
        } catch (Exception e) {
            throw new HandlerException("ARouter::ARouter init logistics center exception! [" + e.getMessage() + "]");
        }
    }

    public static Postcard buildProvider(String serviceName) {
        RouteMeta meta = Warehouse.providersIndex.get(serviceName);
        if (meta == null) {
            return null;
        }
        return new Postcard(meta.getPath(), meta.getGroup());
    }

    public static synchronized void completion(Postcard postcard) {
        if (postcard == null) {
            throw new NoRouteFoundException("ARouter::No postcard!");
        }
        RouteMeta routeMeta = Warehouse.routes.get(postcard.getPath());
        if (routeMeta == null) {
            Class<? extends IRouteGroup> groupMeta = Warehouse.groupsIndex.get(postcard.getGroup());
            if (groupMeta == null) {
                throw new NoRouteFoundException("ARouter::There is no route match the path [" + postcard.getPath() + "], in group [" + postcard.getGroup() + "]");
            }
            try {
                if (ARouter.debuggable()) {
                    ARouter.logger.debug("ARouter::", String.format(Locale.getDefault(), "The group [%s] starts loading, trigger by [%s]", postcard.getGroup(), postcard.getPath()));
                }
                IRouteGroup iGroupInstance = groupMeta.getConstructor(new Class[0]).newInstance(new Object[0]);
                iGroupInstance.loadInto(Warehouse.routes);
                Warehouse.groupsIndex.remove(postcard.getGroup());
                if (ARouter.debuggable()) {
                    ARouter.logger.debug("ARouter::", String.format(Locale.getDefault(), "The group [%s] has already been loaded, trigger by [%s]", postcard.getGroup(), postcard.getPath()));
                }
                completion(postcard);
            } catch (Exception e) {
                throw new HandlerException("ARouter::Fatal exception when loading group meta. [" + e.getMessage() + "]");
            }
        } else {
            postcard.setDestination(routeMeta.getDestination());
            postcard.setType(routeMeta.getType());
            postcard.setPriority(routeMeta.getPriority());
            postcard.setExtra(routeMeta.getExtra());
            Uri rawUri = postcard.getUri();
            if (rawUri != null) {
                Map<String, String> resultMap = TextUtils.splitQueryParameters(rawUri);
                Map<String, Integer> paramsType = routeMeta.getParamsType();
                if (MapUtils.isNotEmpty(paramsType)) {
                    for (Map.Entry<String, Integer> params : paramsType.entrySet()) {
                        setValue(postcard, params.getValue(), params.getKey(), resultMap.get(params.getKey()));
                    }
                    postcard.getExtras().putStringArray(ARouter.AUTO_INJECT, (String[]) paramsType.keySet().toArray(new String[0]));
                }
                postcard.withString(ARouter.RAW_URI, rawUri.toString());
            }
            switch (routeMeta.getType()) {
                case PROVIDER:
                    Class<?> destination = routeMeta.getDestination();
                    IProvider instance = Warehouse.providers.get(destination);
                    if (instance == null) {
                        try {
                            IProvider provider = (IProvider) destination.getConstructor(new Class[0]).newInstance(new Object[0]);
                            provider.init(mContext);
                            Warehouse.providers.put(destination, provider);
                            instance = provider;
                        } catch (Exception e2) {
                            throw new HandlerException("Init provider failed! " + e2.getMessage());
                        }
                    }
                    postcard.setProvider(instance);
                    postcard.greenChannel();
                    break;
                case FRAGMENT:
                    postcard.greenChannel();
                    break;
            }
        }
    }

    private static void setValue(Postcard postcard, Integer typeDef, String key, String value) {
        try {
            if (typeDef != null) {
                if (typeDef.intValue() == TypeKind.BOOLEAN.ordinal()) {
                    postcard.withBoolean(key, Boolean.parseBoolean(value));
                } else if (typeDef.intValue() == TypeKind.BYTE.ordinal()) {
                    postcard.withByte(key, Byte.valueOf(value).byteValue());
                } else if (typeDef.intValue() == TypeKind.SHORT.ordinal()) {
                    postcard.withShort(key, Short.valueOf(value).shortValue());
                } else if (typeDef.intValue() == TypeKind.INT.ordinal()) {
                    postcard.withInt(key, Integer.valueOf(value).intValue());
                } else if (typeDef.intValue() == TypeKind.LONG.ordinal()) {
                    postcard.withLong(key, Long.valueOf(value).longValue());
                } else if (typeDef.intValue() == TypeKind.FLOAT.ordinal()) {
                    postcard.withFloat(key, Float.valueOf(value).floatValue());
                } else if (typeDef.intValue() == TypeKind.DOUBLE.ordinal()) {
                    postcard.withDouble(key, Double.valueOf(value).doubleValue());
                } else if (typeDef.intValue() == TypeKind.STRING.ordinal()) {
                    postcard.withString(key, value);
                } else if (typeDef.intValue() != TypeKind.PARCELABLE.ordinal()) {
                    if (typeDef.intValue() == TypeKind.OBJECT.ordinal()) {
                        postcard.withString(key, value);
                    } else {
                        postcard.withString(key, value);
                    }
                }
            } else {
                postcard.withString(key, value);
            }
        } catch (Throwable ex) {
            ARouter.logger.warning("ARouter::", "LogisticsCenter setValue failed! " + ex.getMessage());
        }
    }

    public static void suspend() {
        Warehouse.clear();
    }
}
