package io.casehub.rule.language.api;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.TYPE})
public @interface RuleModelId {
    String value();
    String[] aliases() default {};
}
