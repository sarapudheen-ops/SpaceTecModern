package com.alibaba.android.arouter.facade.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD})
@Retention(RetentionPolicy.CLASS)
/* loaded from: /home/natta/Downloads/maxi_decompiled/resources/classes.dex */
public @interface Autowired {
    String desc() default "No desc.";

    String name() default "";

    boolean required() default false;
}
